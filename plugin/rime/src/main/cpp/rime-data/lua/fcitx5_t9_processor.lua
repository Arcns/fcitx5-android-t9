local M = {}

local kRejected = 0
local kAccepted = 1
local kNoop = 2

local DIGIT_TO_PREEDIT = {
    ["1"] = "'",
    ["2"] = "a",
    ["3"] = "d",
    ["4"] = "g",
    ["5"] = "j",
    ["6"] = "m",
    ["7"] = "p",
    ["8"] = "t",
    ["9"] = "w",
}

local function is_plain_key(key)
    return not key:release() and not key:shift() and not key:ctrl() and not key:alt() and not key:super()
end

local function normalize_digit_key(repr)
    local digit = repr:match("^([1-9])$")
    if digit then
        return digit
    end

    digit = repr:match("^KP_([1-9])$")
    if digit then
        return digit
    end

    return nil
end

local function refresh_composition(context)
    if context.refresh_non_confirmed_composition then
        context:refresh_non_confirmed_composition()
    end
end

function M.init(env)
    env.namespace = env.name_space or ""
end

function M.func(key, env)
    if not is_plain_key(key) then
        return kNoop
    end

    local context = env.engine.context
    local repr = key:repr()

    if repr == "BackSpace" or repr == "KP_BackSpace" then
        if context.input == "" then
            return kNoop
        end

        context:pop_input(1)
        refresh_composition(context)
        return kAccepted
    end

    local digit = normalize_digit_key(repr)
    if not digit then
        return kNoop
    end

    context:push_input(DIGIT_TO_PREEDIT[digit])
    refresh_composition(context)
    return kAccepted
end

function M.fini(env)
end

return M
