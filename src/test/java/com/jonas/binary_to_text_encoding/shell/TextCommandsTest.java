package com.jonas.binary_to_text_encoding.shell;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextCommandsTest {

	private final TextCommands commands = new TextCommands();

	@Test
	void encodeTextPrintsResultOnOwnLineAfterLabel_TXT1_UI5() {
		assertThat(commands.encodeText("foobar", "64")).isEqualTo("Encoded:\nZm9vYmFy");
	}

	@Test
	void encodeTextKeepsSpaces_TXT4() {
		assertThat(commands.decodeText(commands.encodeText("  hi  ", "64").substring(9), "64")).isEqualTo("Decoded:\n  hi  ");
	}

	@Test
	void emptyValueGivesEmptyResult_TXT5() {
		assertThat(commands.encodeText("", "64")).isEqualTo("Encoded:\n");
		assertThat(commands.decodeText("", "64")).isEqualTo("Decoded:\n");
	}

	@Test
	void roundTripUtf8_TXT7() {
		String encoded = commands.encodeText("café", "64").substring(9);
		assertThat(encoded).isEqualTo("Y2Fmw6k=");
		assertThat(commands.decodeText(encoded, "64")).isEqualTo("Decoded:\ncafé");
	}

	@Test
	void invalidUtf8SuggestsDecodeFile_TXT6_ERR5() {
		assertThat(commands.decodeText("////", "64")).contains("not text").contains("decode-file");
	}

	@Test
	void invalidInputGivesPlainMessage_ERR9() {
		assertThat(commands.decodeText("Zm9*", "64")).isEqualTo("Error: Invalid character '*' at position 4");
	}

	@Test
	void base62RoundTrip_UI9_TXT7() {
		assertThat(commands.encodeText("hello world", "62")).isEqualTo("Encoded:\nAAwf93rvy4aWQVw");
		assertThat(commands.decodeText("AAwf93rvy4aWQVw", "62")).isEqualTo("Decoded:\nhello world");
		assertThat(commands.decodeText(commands.encodeText("café", "62").substring(9), "62")).isEqualTo("Decoded:\ncafé");
	}

	@Test
	void base62RejectsBase64OnlyCharacters_ERR2() {
		assertThat(commands.decodeText("SAP+", "62")).isEqualTo("Error: Invalid character '+' at position 4");
	}

	@Test
	void otherBaseValuesAreRejectedListingBoth_ERR12() {
		assertThat(commands.encodeText("x", "58")).contains("64").contains("62").startsWith("Error");
		assertThat(commands.decodeText("x", "abc")).contains("64").contains("62").startsWith("Error");
	}
}
