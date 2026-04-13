local DIGIT_TO_CODES = {
    ["2"] = { "a", "b", "c" },
    ["3"] = { "d", "e", "f" },
    ["4"] = { "g", "h", "i" },
    ["5"] = { "j", "k", "l" },
    ["6"] = { "m", "n", "o" },
    ["7"] = { "p", "q", "r", "s" },
    ["8"] = { "t", "u", "v" },
    ["9"] = { "w", "x", "y", "z" },
}

local function should_handle(compact_input)
    return compact_input ~= nil and compact_input:match("^[a-z]+[2-9]$") ~= nil
end

local function load_shard(env, prefix)
    local first = prefix:sub(1, 1)
    if first == nil or first == "" then
        return nil
    end
    env.index_cache = env.index_cache or {}
    if env.index_cache[first] ~= nil then
        return env.index_cache[first]
    end

    local ok, shard = pcall(require, "t9_prefix_index_" .. first)
    if ok and type(shard) == "table" then
        env.index_cache[first] = shard
    else
        env.index_cache[first] = false
    end
    return env.index_cache[first]
end

local function candidates_for_prefix(env, prefix, limit)
    local shard = load_shard(env, prefix)
    if type(shard) ~= "table" then
        return {}
    end

    local entries = shard[prefix] or {}
    if #entries <= limit then
        return entries
    end

    local limited = {}
    for index = 1, limit do
        limited[index] = entries[index]
    end
    return limited
end

local function translator(input, seg, env)
    local compact = input:lower():gsub("'", "")
    if not should_handle(compact) then
        return
    end

    local prefix = compact:sub(1, #compact - 1)
    local digit = compact:sub(#compact, #compact)
    local codes = DIGIT_TO_CODES[digit]
    if not codes then
        return
    end

    env.per_code_limit = env.per_code_limit or 6
    env.base_quality = env.base_quality or 110000

    local seen = {}
    local grouped = {}
    local max_group_size = 0
    for _, code in ipairs(codes) do
        local entries = candidates_for_prefix(env, prefix .. code, env.per_code_limit)
        grouped[code] = entries
        if #entries > max_group_size then
            max_group_size = #entries
        end
    end

    local quality = env.base_quality
    for index = 1, max_group_size do
        for _, code in ipairs(codes) do
            local entry = grouped[code][index]
            local text = entry and entry[1] or nil
            local comment = entry and entry[2] or nil
            if text and not seen[text] then
                seen[text] = true
                local cand = Candidate("t9_literal_digit_tail", seg.start, seg._end, text, comment or (prefix .. " " .. code))
                cand.quality = quality
                yield(cand)
                quality = quality - 1
            end
        end
    end
end

return translator
