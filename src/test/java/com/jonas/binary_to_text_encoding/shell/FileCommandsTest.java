package com.jonas.binary_to_text_encoding.shell;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileCommandsTest {

	private final FileCommands commands = new FileCommands();

	@TempDir
	Path dir;

	@Test
	void encodesFileAsOneLineAndReportsSizes_FILE1_FILE3_FILE6() throws IOException {
		Path in = dir.resolve("in.bin");
		Files.write(in, "foobar".repeat(30).getBytes(StandardCharsets.UTF_8));
		Path out = dir.resolve("out.txt");
		String result = commands.encodeFile(in.toString(), out.toString(), p -> true);
		assertThat(result).isEqualTo("Read 180 bytes, wrote 240 characters.");
		assertThat(Files.readString(out)).hasSize(240).doesNotContain("\n");
	}

	@Test
	void binaryRoundTripIsIdentical_FILE8() throws IOException {
		byte[] data = new byte[100_000];
		new Random(1).nextBytes(data);
		Path in = dir.resolve("in.bin");
		Files.write(in, data);
		Path enc = dir.resolve("enc.txt");
		Path dec = dir.resolve("dec.bin");
		commands.encodeFile(in.toString(), enc.toString(), p -> true);
		String result = commands.decodeFile(enc.toString(), dec.toString(), p -> true);
		assertThat(result).contains("wrote 100000 bytes");
		assertThat(Files.readAllBytes(dec)).isEqualTo(data);
	}

	@Test
	void emptyFileGivesEmptyFile_FILE9() throws IOException {
		Path in = dir.resolve("empty");
		Files.write(in, new byte[0]);
		Path out = dir.resolve("out");
		assertThat(commands.encodeFile(in.toString(), out.toString(), p -> true)).startsWith("Read 0 bytes");
		assertThat(Files.size(out)).isZero();
		Path back = dir.resolve("back");
		commands.decodeFile(out.toString(), back.toString(), p -> true);
		assertThat(Files.size(back)).isZero();
	}

	@Test
	void missingInputNamesPathAndReason_ERR6() {
		String missing = dir.resolve("nope").toString();
		assertThat(commands.encodeFile(missing, dir.resolve("o").toString(), p -> true))
				.contains(missing).contains("does not exist");
	}

	@Test
	void folderAsInputIsRejected_ERR6() {
		assertThat(commands.encodeFile(dir.toString(), dir.resolve("o").toString(), p -> true)).contains("is a folder");
	}

	@Test
	void missingOutputFolderIsRejected_ERR7() throws IOException {
		Path in = dir.resolve("in");
		Files.writeString(in, "x");
		String out = dir.resolve("no-such-dir").resolve("o").toString();
		assertThat(commands.encodeFile(in.toString(), out, p -> true)).contains(out).contains("folder does not exist");
	}

	@Test
	void sameFileForInputAndOutputIsRejected_FILE5() throws IOException {
		Path in = dir.resolve("in");
		Files.writeString(in, "x");
		assertThat(commands.encodeFile(in.toString(), in.toString(), p -> true)).contains("different files");
		assertThat(commands.encodeFile(in.toString(), dir.resolve(".").resolve("in").toString(), p -> true))
				.contains("different files");
		assertThat(Files.readString(in)).isEqualTo("x");
	}

	@Test
	void overwriteAsksAndDeclineKeepsFile_FILE4() throws IOException {
		Path in = dir.resolve("in");
		Files.writeString(in, "foo");
		Path out = dir.resolve("out");
		Files.writeString(out, "old");
		assertThat(commands.encodeFile(in.toString(), out.toString(), p -> false)).startsWith("Cancelled");
		assertThat(Files.readString(out)).isEqualTo("old");
		assertThat(commands.encodeFile(in.toString(), out.toString(), p -> true)).startsWith("Read 3 bytes");
		assertThat(Files.readString(out)).isEqualTo("Zm9v");
	}

	@Test
	void failedDecodeCreatesNoOutputAndKeepsExisting_ERR8() throws IOException {
		Path in = dir.resolve("bad");
		Files.writeString(in, "Zm9*");
		Path out = dir.resolve("out");
		assertThat(commands.decodeFile(in.toString(), out.toString(), p -> true))
				.isEqualTo("Error: Invalid character '*' at position 4");
		assertThat(out).doesNotExist();
		Files.writeString(out, "old");
		commands.decodeFile(in.toString(), out.toString(), p -> true);
		assertThat(Files.readString(out)).isEqualTo("old");
	}

	@Test
	void decodeAcceptsLineWrappedInput_ERR1() throws IOException {
		Path in = dir.resolve("wrapped");
		Files.writeString(in, "Zm9v\r\nYmFy\n");
		Path out = dir.resolve("out");
		commands.decodeFile(in.toString(), out.toString(), p -> true);
		assertThat(Files.readString(out)).isEqualTo("foobar");
	}

	@Test
	void fileOverFiftyMegabytesIsRejected_FILE7() throws IOException {
		Path in = dir.resolve("big");
		try (var ch = java.nio.channels.FileChannel.open(in, java.nio.file.StandardOpenOption.CREATE,
				java.nio.file.StandardOpenOption.WRITE)) {
			ch.write(java.nio.ByteBuffer.wrap(new byte[] { 1 }), FileCommands.MAX_BYTES);
		}
		assertThat(commands.encodeFile(in.toString(), dir.resolve("o").toString(), p -> true)).contains("50 MB");
		assertThat(dir.resolve("o")).doesNotExist();
	}
}
