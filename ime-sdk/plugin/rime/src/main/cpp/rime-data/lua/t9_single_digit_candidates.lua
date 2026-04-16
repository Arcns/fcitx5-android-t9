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

local function collect_candidates(mem, code, limit)
    local results = {}
    if not mem:dict_lookup(code, true, limit) then
        return results
    end
    for entry in mem:iter_dict() do
        if entry.text and #entry.text > 0 then
            table.insert(results, entry.text)
            if #results >= limit then
                break
            end
        end
    end
    return results
end

local function translator(input, seg, env)
    local codes = DIGIT_TO_CODES[input]
    if not codes or #input ~= 1 then
        return
    end
    env.mem = env.mem or Memory(env.engine, env.engine.schema)
    env.per_code_limit = env.per_code_limit or 32
    env.base_quality = env.base_quality or 100000

    local seen = {}
    local grouped = {}
    local max_group_size = 0
    for _, code in ipairs(codes) do
        local words = collect_candidates(env.mem, code, env.per_code_limit)
        grouped[code] = words
        if #words > max_group_size then
            max_group_size = #words
        end
    end

    local quality = env.base_quality
    for index = 1, max_group_size do
        for _, code in ipairs(codes) do
            local text = grouped[code][index]
            if text and not seen[text] then
                seen[text] = true
                local cand = Candidate("t9_single_digit", seg.start, seg._end, text, code)
                cand.quality = quality
                yield(cand)
                quality = quality - 1
            end
        end
    end
end

return translator
