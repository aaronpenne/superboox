package com.superboox.quickaccess

import com.superboox.quickaccess.PinPrompt.Node
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinPromptTest {
    private fun keypad() = ('0'..'9').map { Node(it.toString()) }

    @Test fun passwordFlag() = assertEquals("password field", PinPrompt.match(sequenceOf(Node("", isPassword = true))))

    // TYPE_CLASS_NUMBER (2) | TYPE_NUMBER_VARIATION_PASSWORD (16); inlined because android.jar stubs aren't usable on the JVM.
    @Test fun numberPasswordInput() = assertEquals("number password field", PinPrompt.match(sequenceOf(Node("", inputType = 0x12))))

    @Test fun plainNumberInputIsNot() = assertNull(PinPrompt.match(sequenceOf(Node("", inputType = 0x02))))

    @Test fun digitKeypad() = assertEquals("digit keypad", PinPrompt.match((listOf(Node("Enter PIN")) + keypad()).asSequence()))

    @Test fun partialDigitsAreNot() = assertNull(PinPrompt.match(keypad().drop(1).asSequence()))

    @Test fun pageNumbersAndTitlesAreNot() =
        assertNull(PinPrompt.match(listOf("1", "2", "3", "12", "Meeting 2024", "1/10").map(::Node).asSequence()))
}
