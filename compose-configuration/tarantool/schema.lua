local applicationUsername = os.getenv('TARANTOOL_USERNAME')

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
    { name = 'last_read_at', type = 'datetime', is_nullable = true },
    { name = 'unread_count', type = 'integer', is_nullable = true },
})
sagaLog:create_index('primary', {
    parts = { 'operation_id' },
    if_not_exists = true,
})
sagaLog:create_index('by_status', {
    parts = { 'status', 'operation_id' },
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
function(dialog_id, from_user_id, to_user_id, text, created_at)
    local message_id = require('uuid').new()
    box.space.dialog_messages:insert({
        message_id, dialog_id, from_user_id, to_user_id, text, created_at
    })
    box.space.saga_log:insert({
        message_id,
        'send',
        'local_saved',
        message_id,
        to_user_id,
        box.NULL,
        box.NULL,
        box.NULL
    })
    return message_id
end
]])

replaceStoredFunction('saga_mark_compensating', [[
function(operation_id)
    local saga_entry = box.space.saga_log:get(operation_id)
    if saga_entry == nil then
        return
    end
    if saga_entry.message_id ~= nil then
        box.space.dialog_messages:delete(saga_entry.message_id)
    end
    box.space.saga_log:update(operation_id, {{ '=', 'status', 'compensating' }})
    return 'compensating'
end
]])

replaceStoredFunction('saga_mark_completed', [[
function(operation_id)
    local saga_entry = box.space.saga_log:get(operation_id)
    if saga_entry == nil then
        return
    end
    box.space.saga_log:update(operation_id, {{ '=', 'status', 'completed' }})
    return 'completed'
end
]])

replaceStoredFunction('dialog_list', [[
function(dialog_id)
    local messages = {}
    for _, message in box.space.dialog_messages.index.dialog_created:pairs(
        { dialog_id }, { iterator = 'REQ' }
    ) do
        if message.dialog_id ~= dialog_id then
            break
        end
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
