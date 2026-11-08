package com.jonas.binary_to_text_encoding.shell;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextCommandsTest {

	private final TextCommands commands = new TextCommands();

	@Test
	void encodeTextPrintsResultOnOwnLineAfterLabel_TXT1_UI5() {
		assertThat(commands.encodeText("foobar")).isEqualTo("Encoded:\nZm9vYmFy");
	}

	@Test
	void encodeTextKeepsSpaces_TXT4() {
		assertThat(commands.decodeText(commands.encodeText("  hi  ").substring(9))).isEqualTo("Decoded:\n  hi  ");
	}

	@Test
	void emptyValueGivesEmptyResult_TXT5() {
		assertThat(commands.encodeText("")).isEqualTo("Encoded:\n");
		assertThat(commands.decodeText("")).isEqualTo("Decoded:\n");
	}

	@Test
	void roundTripUtf8_TXT7() {
		String encoded = commands.encodeText("café").substring(9);
		assertThat(encoded).isEqualTo("Y2Fmw6k=");
		assertThat(commands.decodeText(encoded)).isEqualTo("Decoded:\ncafé");
	}

	@Test
	void invalidUtf8SuggestsDecodeFile_TXT6_ERR5() {
		assertThat(commands.decodeText("////")).contains("not text").contains("decode-file");
	}

	@Test
	void invalidInputGivesPlainMessage_ERR9() {
		assertThat(commands.decodeText("Zm9*")).isEqualTo("Error: Invalid character '*' at position 4");
	}
}
