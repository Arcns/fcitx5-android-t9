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
    if compact_input == nil or compact_input == "" then
        return false
    end
    if #compact_input < 2 or #compact_input > 5 then
        return false
    end
    if compact_input:match("^[2-9]$") then
        return false
    end
    return compact_input:match("^[a-z2-9]+$") ~= nil
end

local function expand_prefixes(input, max_expansions)
    local expansions = { "" }
    for index = 1, #input do
        local ch = input:sub(index, index)
        local choices = DIGIT_TO_CODES[ch] or { ch }
        local next_expansions = {}
        for _, prefix in ipairs(expansions) do
            for _, choice in ipairs(choices) do
                table.insert(next_expansions, prefix .. choice)
                if #next_expansions > max_expansions then
                    return {}
                end
            end
        end
        expansions = next_expansions
    end
    return expansions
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

local function candidates_for_prefix(env, prefix)
    local shard = load_shard(env, prefix)
    if type(shard) ~= "table" then
        return {}
    end
    return shard[prefix] or {}
end

local function translator(input, seg, env)
    env.base_quality = env.base_quality or 120000
    env.max_expansions = env.max_expansions or 81

    local compact = input:lower():gsub("'", "")
    if not should_handle(compact) then
        return
    end

    local prefixes = expand_prefixes(compact, env.max_expansions)
    if #prefixes == 0 then
        return
    end

    local grouped = {}
    local max_group_size = 0
    for _, prefix in ipairs(prefixes) do
        local entries = candidates_for_prefix(env, prefix)
        grouped[prefix] = entries
        if #entries > max_group_size then
            max_group_size = #entries
        end
    end

    local seen = {}
    local quality = env.base_quality
    for index = 1, max_group_size do
        for _, prefix in ipairs(prefixes) do
            local entry = grouped[prefix][index]
            if entry ~= nil then
                local text = entry[1]
                local comment = entry[2]
                if text ~= nil and not seen[text] then
                    seen[text] = true
                    local cand = Candidate("t9_ambiguous", seg.start, seg._end, text, comment or prefix)
                    cand.quality = quality
                    yield(cand)
                    quality = quality - 1
                end
            end
        end
    end
end

return translator
