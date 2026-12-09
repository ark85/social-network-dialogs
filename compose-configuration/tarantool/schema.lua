local applicationUsername = os.getenv('TARANTOOL_USERNAME')
local sagaRetryDelaySeconds = tonumber(os.getenv('SAGA_RETRY_DELAY_SECONDS'))

local dialogMessages = box.schema.space.create('dialog_messages', { if_not_exists = true })
dialogMessages:format({
    { name = 'id', type = 'uuid' },
    { name = 'dialog_id', type = 'uuid' },
    { name = 'from_user_id', type = 'uuid' },
    { name = 'to_user_id', type = 'uuid' },
    { name = 'text', type = 'string', is_nullable = true },
    { name = 'created_at', type = 'datetime' },
})
dialogMessages:create_index('primary', {
    parts = { 'id' },
    if_not_exists = true,
})
dialogMessages:create_index('dialog_created', {
    parts = { 'dialog_id', 'created_at', 'id' },
    unique = true,
    if_not_exists = true,
})

local dialogReads = box.schema.space.create('dialog_reads', { if_not_exists = true })
dialogReads:format({
    { name = 'user_id', type = 'uuid' },
    { name = 'dialog_id', type = 'uuid' },
    { name = 'last_read_at', type = 'datetime' },
})
dialogReads:create_index('primary', {
    parts = { 'user_id', 'dialog_id' },
    if_not_exists = true,
})

local sagaLog = box.schema.space.create('saga_log', { if_not_exists = true })
sagaLog:format({
    { name = 'operation_id', type = 'uuid' },
    { name = 'operation_type', type = 'string' },
    { name = 'status', type = 'string' },
    { name = 'message_id', type = 'uuid', is_nullable = true },
    { name = 'user_id', type = 'uuid', is_nullable = true },
    { name = 'dialog_id', type = 'uuid', is_nullable = true },
    { name = 'previous_last_read_at', type = 'datetime', is_nullable = true },
    { name = 'read_at', type = 'datetime', is_nullable = true },
    { name = 'unread_messages_change', type = 'integer' },
    { name = 'retry_at', type = 'datetime' },
})
sagaLog:create_index('primary', {
    parts = { 'operation_id' },
    if_not_exists = true,
})
sagaLog:create_index('status_retry', {
    parts = { 'status', 'retry_at', 'operation_id' },
    unique = false,
    if_not_exists = true,
})

local function replaceStoredFunction(functionName, functionBody)
    if box.func[functionName] ~= nil then
        box.schema.func.drop(functionName)
    end
    box.schema.func.create(functionName, {
        language = 'LUA',
        body = functionBody,
        setuid = true,
    })
    box.schema.user.grant(applicationUsername, 'execute', 'function', functionName, { if_not_exists = true })
end

replaceStoredFunction('dialog_send', [[
function(dialog_id, from_user_id, to_user_id, text)
    local message_id = require('uuid').new()
    box.space.dialog_messages:insert({
        message_id, dialog_id, from_user_id, to_user_id, text, require('datetime').now()
    })
    box.space.saga_log:insert({
        message_id,
        'send',
        'pending',
        message_id,
        to_user_id,
        box.NULL,
        box.NULL,
        box.NULL,
        1,
        require('datetime').now():add({ sec = ]] .. sagaRetryDelaySeconds .. [[ })
    })
    return message_id
end
]])

replaceStoredFunction('saga_mark_compensating', [[
function(operation_id)
    local saga_entry = box.space.saga_log:get(operation_id)
    if saga_entry == nil then
        return 'finished'
    end
    if saga_entry.status ~= 'pending' then
        return saga_entry.status
    end
    if saga_entry.operation_type == 'read' then
        local dialog_read_entry = box.space.dialog_reads:get({ saga_entry.user_id, saga_entry.dialog_id })
        if dialog_read_entry == nil or dialog_read_entry.last_read_at ~= saga_entry.read_at then
            return 'outdated'
        end
        if saga_entry.previous_last_read_at == nil then
            box.space.dialog_reads:delete({ saga_entry.user_id, saga_entry.dialog_id })
        else
            box.space.dialog_reads:replace({
                saga_entry.user_id,
                saga_entry.dialog_id,
                saga_entry.previous_last_read_at
            })
        end
    end
    box.space.saga_log:update(operation_id, {{ '=', 'status', 'compensating' }})
    return 'compensating'
end
]])

replaceStoredFunction('saga_complete', [[
function(operation_id)
    local saga_entry = box.space.saga_log:get(operation_id)
    if saga_entry == nil then
        return 'finished'
    end
    if saga_entry.status ~= 'pending' then
        return saga_entry.status
    end
    box.space.saga_log:delete(operation_id)
    return 'finished'
end
]])

replaceStoredFunction('saga_complete_compensation', [[
function(operation_id)
    local saga_entry = box.space.saga_log:get(operation_id)
    if saga_entry == nil then
        return 'finished'
    end
    if saga_entry.status ~= 'compensating' then
        return saga_entry.status
    end
    box.space.saga_log:delete(operation_id)
    return 'finished'
end
]])

replaceStoredFunction('dialog_read', [[
function(user_id, dialog_id)
    local read_at = require('datetime').now()
    local dialog_read_entry = box.space.dialog_reads:get({ user_id, dialog_id })
    local old_last_read_at = box.NULL
    if dialog_read_entry ~= nil then
        old_last_read_at = dialog_read_entry.last_read_at
    end

    local unread_count = 0
    for _, message in box.space.dialog_messages.index.dialog_created:pairs(
        { dialog_id }, { iterator = 'EQ' }
    ) do
        if message.to_user_id == user_id and (old_last_read_at == nil or message.created_at > old_last_read_at) then
            unread_count = unread_count + 1
        end
    end

    box.space.dialog_reads:replace({ user_id, dialog_id, read_at })
    if unread_count == 0 then
        return { operationId = box.NULL, unreadCount = 0 }
    end

    local operation_id = require('uuid').new()
    box.space.saga_log:insert({
        operation_id,
        'read',
        'pending',
        box.NULL,
        user_id,
        dialog_id,
        old_last_read_at,
        read_at,
        -unread_count,
        require('datetime').now():add({ sec = ]] .. sagaRetryDelaySeconds .. [[ })
    })
    return { operationId = operation_id, unreadCount = unread_count }
end
]])

replaceStoredFunction('saga_take_for_retry', [[
function()
    local datetime = require('datetime')
    local now = datetime.now()
    for _, status in ipairs({ 'pending', 'compensating' }) do
        local saga_entry = box.space.saga_log.index.status_retry:select(
            { status }, { iterator = 'EQ', limit = 1 }
        )[1]
        if saga_entry ~= nil and saga_entry.retry_at <= now then
            box.space.saga_log:update(saga_entry.operation_id, {
                { '=', 'retry_at', datetime.now():add({ sec = ]] .. sagaRetryDelaySeconds .. [[ }) }
            })
            return {
                operationId = saga_entry.operation_id,
                status = saga_entry.status,
                userId = saga_entry.user_id,
                unreadMessagesChange = saga_entry.unread_messages_change
            }
        end
    end
end
]])

replaceStoredFunction('dialog_list', [[
function(dialog_id)
    local messages = {}
    for _, message in box.space.dialog_messages.index.dialog_created:pairs(
        { dialog_id }, { iterator = 'REQ' }
    ) do
        table.insert(messages, {
            id = message.id,
            dialogId = message.dialog_id,
            fromUserId = message.from_user_id,
            toUserId = message.to_user_id,
            text = message.text,
            creationDateTime = message.created_at,
        })
    end
    return unpack(messages)
end
]])
