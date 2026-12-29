package com.iboard.engine

object KeyboardLayouts {

    private val accentedMap: Map<String, List<String>> = mapOf(
        "a" to listOf("a", "à", "á", "â", "ä", "æ", "ã", "å", "ā"),
        "c" to listOf("c", "ç", "ć", "č"),
        "e" to listOf("e", "è", "é", "ê", "ë", "ē", "ė", "ę"),
        "i" to listOf("i", "ì", "í", "î", "ï", "ī", "į"),
        "l" to listOf("l", "ł"),
        "n" to listOf("n", "ñ", "ń"),
        "o" to listOf("o", "ò", "ó", "ô", "ö", "œ", "ø", "ō", "õ"),
        "s" to listOf("s", "ß", "ś", "š"),
        "u" to listOf("u", "ù", "ú", "û", "ü", "ū"),
        "y" to listOf("y", "ÿ"),
        "z" to listOf("z", "ž", "ź", "ż"),
        "-" to listOf("-", "–", "—", "•"),
        "/" to listOf("/", "\\"),
        "$" to listOf("$", "Rp", "€", "£", "¥", "₩", "¢"),
        "&" to listOf("&", "§"),
        "\"" to listOf("\"", "“", "”", "«", "»"),
        "." to listOf(".", "…", ",", "!", "?"),
        "?" to listOf("?", "¿"),
        "!" to listOf("!", "¡"),
        "'" to listOf("'", "’", "‘", "`"),
        "%" to listOf("%", "‰"),
        "=" to listOf("=", "≈", "≠"),
        "0" to listOf("0", "°")
    )

    fun buildLayout(
        mode: KeyboardMode,
        shiftState: ShiftState,
        fieldConfig: InputFieldConfig,
        activeLanguage: String,
        showNumberRow: Boolean
    ): KeyboardLayout {
        return when (mode) {
            KeyboardMode.ALPHA -> buildAlphaLayout(
                shiftState = shiftState,
                fieldConfig = fieldConfig,
                activeLanguage = activeLanguage,
                showNumberRow = showNumberRow
            )
            KeyboardMode.SYMBOLS_1 -> buildSymbols1Layout(fieldConfig, activeLanguage)
            KeyboardMode.SYMBOLS_2 -> buildSymbols2Layout(fieldConfig, activeLanguage)
            KeyboardMode.NUMERIC -> buildNumericLayout(fieldConfig)
            KeyboardMode.PHONE -> buildPhoneLayout(fieldConfig)
        }
    }

    private fun buildAlphaLayout(
        shiftState: ShiftState,
        fieldConfig: InputFieldConfig,
        activeLanguage: String,
        showNumberRow: Boolean
    ): KeyboardLayout {
        val upper = shiftState != ShiftState.OFF
        val rows = mutableListOf<KeyboardRow>()

        if (showNumberRow) {
            rows += KeyboardRow(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { digit ->
                    charKey(digit, digit, alternates = accentedMap[digit] ?: emptyList())
                }
            )
        }

        val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { ch ->
            val display = if (upper) ch.uppercase() else ch
            charKey(ch, display, alternates = alternatesFor(ch, upper))
        }
        rows += KeyboardRow(row1)

        val row2Keys = mutableListOf<KeySpec>()
        row2Keys += spacer(0.5f, "spacer_r2_l")
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").forEach { ch ->
            val display = if (upper) ch.uppercase() else ch
            row2Keys += charKey(ch, display, alternates = alternatesFor(ch, upper))
        }
        row2Keys += spacer(0.5f, "spacer_r2_r")
        rows += KeyboardRow(row2Keys)

        val row3Keys = mutableListOf<KeySpec>()
        row3Keys += KeySpec(
            id = "key_shift",
            label = when (shiftState) {
                ShiftState.OFF -> "⇧"
                ShiftState.ON -> "⬆"
                ShiftState.CAPS_LOCK -> "⇪"
            },
            action = KeyAction.Shift,
            widthWeight = 1.35f,
            style = if (shiftState == ShiftState.OFF) KeyStyle.SPECIAL else KeyStyle.NORMAL,
            supportsPopup = false
        )
        row3Keys += spacer(0.15f, "spacer_r3_l")
        listOf("z", "x", "c", "v", "b", "n", "m").forEach { ch ->
            val display = if (upper) ch.uppercase() else ch
            row3Keys += charKey(ch, display, alternates = alternatesFor(ch, upper))
        }
        row3Keys += spacer(0.15f, "spacer_r3_r")
        row3Keys += KeySpec(
            id = "key_backspace",
            label = "⌫",
            action = KeyAction.Backspace,
            widthWeight = 1.35f,
            style = KeyStyle.SPECIAL,
            supportsPopup = false,
            repeatable = true
        )
        rows += KeyboardRow(row3Keys)

        rows += buildBottomRow(
            leftModeTarget = KeyboardMode.SYMBOLS_1,
            leftModeLabel = "123",
            fieldConfig = fieldConfig,
            activeLanguage = activeLanguage
        )

        return KeyboardLayout(
            mode = KeyboardMode.ALPHA,
            rows = rows,
            totalUnitsPerRow = 10f
        )
    }

    private fun buildSymbols1Layout(
        fieldConfig: InputFieldConfig,
        activeLanguage: String
    ): KeyboardLayout {
        val currency = if (activeLanguage == "id") "Rp" else "$"
        val row1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { ch ->
            charKey(ch, ch, alternates = accentedMap[ch] ?: emptyList())
        }
        val row2 = listOf("-", "/", ":", ";", "(", ")", currency, "&", "@", "\"").map { ch ->
            val alts = if (ch == "Rp") accentedMap["$"] ?: emptyList() else accentedMap[ch] ?: emptyList()
            charKey(ch, ch, alternates = alts)
        }
        val row3 = mutableListOf<KeySpec>().apply {
            add(
                KeySpec(
                    id = "key_sym2",
                    label = "#+=",
                    action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_2),
                    widthWeight = 1.35f,
                    style = KeyStyle.SPECIAL,
                    supportsPopup = false
                )
            )
            add(spacer(0.15f, "spacer_s1_l"))
            listOf(".", ",", "?", "!", "'").forEach { ch ->
                add(
                    charKey(
                        base = ch,
                        display = ch,
                        weight = 1.4f,
                        alternates = accentedMap[ch] ?: emptyList()
                    )
                )
            }
            add(spacer(0.15f, "spacer_s1_r"))
            add(
                KeySpec(
                    id = "key_backspace",
                    label = "⌫",
                    action = KeyAction.Backspace,
                    widthWeight = 1.35f,
                    style = KeyStyle.SPECIAL,
                    supportsPopup = false,
                    repeatable = true
                )
            )
        }
        val row4 = buildBottomRow(
            leftModeTarget = KeyboardMode.ALPHA,
            leftModeLabel = "ABC",
            fieldConfig = fieldConfig,
            activeLanguage = activeLanguage
        )
        return KeyboardLayout(
            mode = KeyboardMode.SYMBOLS_1,
            rows = listOf(KeyboardRow(row1), KeyboardRow(row2), KeyboardRow(row3), row4),
            totalUnitsPerRow = 10f
        )
    }

    private fun buildSymbols2Layout(
        fieldConfig: InputFieldConfig,
        activeLanguage: String
    ): KeyboardLayout {
        val row1 = listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map { ch ->
            charKey(ch, ch, alternates = accentedMap[ch] ?: emptyList())
        }
        val row2 = listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map { ch ->
            charKey(ch, ch, alternates = accentedMap[ch] ?: emptyList())
        }
        val row3 = mutableListOf<KeySpec>().apply {
            add(
                KeySpec(
                    id = "key_sym1",
                    label = "123",
                    action = KeyAction.SwitchMode(KeyboardMode.SYMBOLS_1),
                    widthWeight = 1.35f,
                    style = KeyStyle.SPECIAL,
                    supportsPopup = false
                )
            )
            add(spacer(0.15f, "spacer_s2_l"))
            listOf(".", ",", "?", "!", "'").forEach { ch ->
                add(
                    charKey(
                        base = ch,
                        display = ch,
                        weight = 1.4f,
                        alternates = accentedMap[ch] ?: emptyList()
                    )
                )
            }
            add(spacer(0.15f, "spacer_s2_r"))
            add(
                KeySpec(
                    id = "key_backspace",
                    label = "⌫",
                    action = KeyAction.Backspace,
                    widthWeight = 1.35f,
                    style = KeyStyle.SPECIAL,
                    supportsPopup = false,
                    repeatable = true
                )
            )
        }
        val row4 = buildBottomRow(
            leftModeTarget = KeyboardMode.ALPHA,
            leftModeLabel = "ABC",
            fieldConfig = fieldConfig,
            activeLanguage = activeLanguage
        )
        return KeyboardLayout(
            mode = KeyboardMode.SYMBOLS_2,
            rows = listOf(KeyboardRow(row1), KeyboardRow(row2), KeyboardRow(row3), row4),
            totalUnitsPerRow = 10f
        )
    }

    private fun buildNumericLayout(fieldConfig: InputFieldConfig): KeyboardLayout {
        val actionLabel = if (fieldConfig.enterAction == EnterActionType.RETURN) "done" else fieldConfig.enterLabel
        val rows = listOf(
            KeyboardRow(
                listOf(
                    numKey("1", ""),
                    numKey("2", "ABC"),
                    numKey("3", "DEF"),
                    KeySpec("key_minus", "-", action = KeyAction.Character("-"), widthWeight = 0.85f, style = KeyStyle.SPECIAL)
                )
            ),
            KeyboardRow(
                listOf(
                    numKey("4", "GHI"),
                    numKey("5", "JKL"),
                    numKey("6", "MNO"),
                    KeySpec("key_space_num", "␣", action = KeyAction.Space, widthWeight = 0.85f, style = KeyStyle.SPECIAL, supportsPopup = false)
                )
            ),
            KeyboardRow(
                listOf(
                    numKey("7", "PQRS"),
                    numKey("8", "TUV"),
                    numKey("9", "WXYZ"),
                    KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, widthWeight = 0.85f, style = KeyStyle.SPECIAL, supportsPopup = false, repeatable = true)
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("key_dot", ".", action = KeyAction.Character("."), widthWeight = 1f, style = KeyStyle.SPECIAL),
                    numKey("0", "+"),
                    KeySpec("key_comma", ",", action = KeyAction.Character(","), widthWeight = 1f, style = KeyStyle.SPECIAL),
                    KeySpec("key_enter", actionLabel, action = KeyAction.Enter, widthWeight = 0.85f, style = KeyStyle.ACTION, supportsPopup = false)
                )
            )
        )
        return KeyboardLayout(mode = KeyboardMode.NUMERIC, rows = rows, totalUnitsPerRow = 3.85f)
    }

    private fun buildPhoneLayout(fieldConfig: InputFieldConfig): KeyboardLayout {
        val actionLabel = if (fieldConfig.enterAction == EnterActionType.RETURN) "done" else fieldConfig.enterLabel
        val rows = listOf(
            KeyboardRow(
                listOf(
                    numKey("1", ""),
                    numKey("2", "ABC"),
                    numKey("3", "DEF"),
                    KeySpec("key_plus", "+", action = KeyAction.Character("+"), widthWeight = 0.85f, style = KeyStyle.SPECIAL)
                )
            ),
            KeyboardRow(
                listOf(
                    numKey("4", "GHI"),
                    numKey("5", "JKL"),
                    numKey("6", "MNO"),
                    KeySpec("key_star", "*", action = KeyAction.Character("*"), widthWeight = 0.85f, style = KeyStyle.SPECIAL)
                )
            ),
            KeyboardRow(
                listOf(
                    numKey("7", "PQRS"),
                    numKey("8", "TUV"),
                    numKey("9", "WXYZ"),
                    KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, widthWeight = 0.85f, style = KeyStyle.SPECIAL, supportsPopup = false, repeatable = true)
                )
            ),
            KeyboardRow(
                listOf(
                    KeySpec("key_hash", "#", action = KeyAction.Character("#"), widthWeight = 1f, style = KeyStyle.SPECIAL),
                    numKey("0", "+"),
                    KeySpec("key_pause", ",", action = KeyAction.Character(","), widthWeight = 1f, style = KeyStyle.SPECIAL),
                    KeySpec("key_enter", actionLabel, action = KeyAction.Enter, widthWeight = 0.85f, style = KeyStyle.ACTION, supportsPopup = false)
                )
            )
        )
        return KeyboardLayout(mode = KeyboardMode.PHONE, rows = rows, totalUnitsPerRow = 3.85f)
    }

    private fun buildBottomRow(
        leftModeTarget: KeyboardMode,
        leftModeLabel: String,
        fieldConfig: InputFieldConfig,
        activeLanguage: String
    ): KeyboardRow {
        val spaceLabel = if (activeLanguage == "id") "spasi" else "space"
        val enterStyle = if (fieldConfig.enterAction == EnterActionType.RETURN) {
            KeyStyle.SPECIAL
        } else {
            KeyStyle.ACTION
        }

        val keys = mutableListOf<KeySpec>()
        keys += KeySpec(
            id = "key_mode_switch",
            label = leftModeLabel,
            action = KeyAction.SwitchMode(leftModeTarget),
            widthWeight = 1.25f,
            style = KeyStyle.SPECIAL,
            supportsPopup = false
        )
        keys += KeySpec(
            id = "key_lang",
            label = if (activeLanguage == "id") "ID" else "EN",
            action = KeyAction.SwitchLanguage,
            widthWeight = 1.10f,
            style = KeyStyle.SPECIAL,
            supportsPopup = false
        )

        when (fieldConfig.fieldType) {
            InputFieldType.EMAIL -> {
                keys += KeySpec(
                    id = "key_space",
                    label = spaceLabel,
                    action = KeyAction.Space,
                    widthWeight = 3.35f,
                    style = KeyStyle.SPACE,
                    supportsPopup = false
                )
                keys += charKey("@", "@", weight = 0.95f)
                keys += charKey(".", ".", weight = 0.95f, alternates = listOf(".", ".com", ".co.id", ".org"))
                keys += KeySpec(
                    id = "key_enter",
                    label = fieldConfig.enterLabel,
                    action = KeyAction.Enter,
                    widthWeight = 2.40f,
                    style = enterStyle,
                    supportsPopup = false
                )
            }
            InputFieldType.URL -> {
                keys += KeySpec(
                    id = "key_space",
                    label = spaceLabel,
                    action = KeyAction.Space,
                    widthWeight = 2.65f,
                    style = KeyStyle.SPACE,
                    supportsPopup = false
                )
                keys += charKey(".", ".", weight = 0.85f)
                keys += charKey("/", "/", weight = 0.85f)
                keys += KeySpec(
                    id = "key_dotcom",
                    label = ".com",
                    action = KeyAction.TextSnippet(".com"),
                    widthWeight = 1.25f,
                    style = KeyStyle.NORMAL,
                    longPressAlternates = listOf(".com", ".co.id", ".id", ".org", ".net")
                )
                keys += KeySpec(
                    id = "key_enter",
                    label = fieldConfig.enterLabel,
                    action = KeyAction.Enter,
                    widthWeight = 2.05f,
                    style = enterStyle,
                    supportsPopup = false
                )
            }
            else -> {
                keys += KeySpec(
                    id = "key_space",
                    label = spaceLabel,
                    action = KeyAction.Space,
                    widthWeight = 5.20f,
                    style = KeyStyle.SPACE,
                    supportsPopup = false
                )
                keys += KeySpec(
                    id = "key_enter",
                    label = fieldConfig.enterLabel,
                    action = KeyAction.Enter,
                    widthWeight = 2.45f,
                    style = enterStyle,
                    supportsPopup = false
                )
            }
        }
        return KeyboardRow(keys)
    }

    private fun alternatesFor(baseLower: String, upper: Boolean): List<String> {
        val list = accentedMap[baseLower] ?: return emptyList()
        return if (upper) list.map { it.uppercase() } else list
    }

    private fun charKey(
        base: String,
        display: String,
        weight: Float = 1.0f,
        alternates: List<String> = emptyList()
    ): KeySpec = KeySpec(
        id = "key_$base",
        label = display,
        action = KeyAction.Character(display),
        widthWeight = weight,
        style = KeyStyle.NORMAL,
        longPressAlternates = alternates
    )

    private fun numKey(digit: String, letters: String): KeySpec = KeySpec(
        id = "key_num_$digit",
        label = digit,
        subLabel = letters.ifEmpty { null },
        action = KeyAction.Character(digit),
        widthWeight = 1.0f,
        style = KeyStyle.NORMAL,
        longPressAlternates = if (digit == "0") listOf("0", "+") else emptyList(),
        supportsPopup = false
    )

    private fun spacer(weight: Float, id: String): KeySpec = KeySpec(
        id = id,
        label = "",
        action = KeyAction.Character(""),
        widthWeight = weight,
        style = KeyStyle.NORMAL,
        isSpacer = true,
        supportsPopup = false
    )
}
