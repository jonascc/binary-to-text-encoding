package com.jonas.binary_to_text_encoding.shell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Path;
import java.util.function.Predicate;

import com.jonas.binary_to_text_encoding.codec.Base64Codec;
import com.jonas.binary_to_text_encoding.codec.BinaryTextCodec;
import com.jonas.binary_to_text_encoding.codec.InvalidEncodingException;

import org.springframework.shell.core.command.CommandContext;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

/**
 * Shell commands that encode and decode files (FILE-1 to FILE-10). Base64 only (FILE-10).
 * Files are decoded fully in memory before anything is written, so a failure never touches the output (ERR-8).
 */
@Component
public class FileCommands {

	static final long MAX_BYTES = 50L * 1024 * 1024;

	private final BinaryTextCodec codec = new Base64Codec();

	@Command(name = "encode-file", description = "Encode a file as Base64 text")
	public String encodeFile(
			@Option(longName = "input", shortName = 'i', description = "The file to read", required = true) String input,
			@Option(longName = "output", shortName = 'o', description = "The file to write", required = true) String output,
			CommandContext context) {
		return encodeFile(input, output, path -> confirmOverwrite(context, path));
	}

	@Command(name = "decode-file", description = "Decode a Base64 text file to its original bytes")
	public String decodeFile(
			@Option(longName = "input", shortName = 'i', description = "The file to read", required = true) String input,
			@Option(longName = "output", shortName = 'o', description = "The file to write", required = true) String output,
			CommandContext context) {
		return decodeFile(input, output, path -> confirmOverwrite(context, path));
	}

	String encodeFile(String input, String output, Predicate<Path> confirmOverwrite) {
		try {
			Paths paths = checkPaths(input, output);
			byte[] data = readInput(paths.input());
			byte[] encoded = codec.encode(data).getBytes(StandardCharsets.US_ASCII);
			return write(paths.output(), encoded, confirmOverwrite,
					"Read " + data.length + " bytes, wrote " + encoded.length + " characters.");
		}
		catch (FileProblem e) {
			return "Error: " + e.getMessage();
		}
		catch (RuntimeException e) {
			return "Error: something went wrong (" + e.getMessage() + ")";
		}
	}

	String decodeFile(String input, String output, Predicate<Path> confirmOverwrite) {
		try {
			Paths paths = checkPaths(input, output);
			byte[] raw = readInput(paths.input());
			byte[] decoded = codec.decode(new String(raw, StandardCharsets.ISO_8859_1));
			return write(paths.output(), decoded, confirmOverwrite,
					"Read " + raw.length + " characters, wrote " + decoded.length + " bytes.");
		}
		catch (InvalidEncodingException e) {
			return "Error: " + e.getMessage();
		}
		catch (FileProblem e) {
			return "Error: " + e.getMessage();
		}
		catch (RuntimeException e) {
			return "Error: something went wrong (" + e.getMessage() + ")";
		}
	}

	private record Paths(Path input, Path output) {
	}

	private static Paths checkPaths(String input, String output) {
		Path in = toPath(input);
		Path out = toPath(output);
		if (!Files.exists(in)) {
			throw new FileProblem("Cannot read '" + input + "': the file does not exist");
		}
		if (Files.isDirectory(in)) {
			throw new FileProblem("Cannot read '" + input + "': it is a folder");
		}
		if (!Files.isReadable(in)) {
			throw new FileProblem("Cannot read '" + input + "': no permission to read it");
		}
		if (Files.isDirectory(out)) {
			throw new FileProblem("Cannot write '" + output + "': it is a folder");
		}
		if (sameFile(in, out)) {
			throw new FileProblem("The input and output must be different files");
		}
		Path parent = out.toAbsolutePath().getParent();
		if (parent != null && !Files.isDirectory(parent)) {
			throw new FileProblem("Cannot write '" + output + "': the folder does not exist");
		}
		return new Paths(in, out);
	}

	private static Path toPath(String text) {
		try {
			return Path.of(text);
		}
		catch (InvalidPathException e) {
			throw new FileProblem("Invalid path '" + text + "': " + e.getReason());
		}
	}

	private static boolean sameFile(Path in, Path out) {
		try {
			if (Files.exists(out)) {
				return Files.isSameFile(in, out);
			}
		}
		catch (IOException e) {
			// fall through to the path comparison
		}
		return in.toAbsolutePath().normalize().equals(out.toAbsolutePath().normalize());
	}

	private static byte[] readInput(Path in) {
		try {
			if (Files.size(in) > MAX_BYTES) {
				throw new FileProblem("Cannot read '" + in + "': the file is larger than the 50 MB limit");
			}
			return Files.readAllBytes(in);
		}
		catch (IOException e) {
			throw new FileProblem("Cannot read '" + in + "': " + reason(e));
		}
	}

	private static String write(Path out, byte[] bytes, Predicate<Path> confirmOverwrite, String summary) {
		if (Files.exists(out) && !confirmOverwrite.test(out)) {
			return "Cancelled: '" + out + "' was not overwritten.";
		}
		try {
			Files.write(out, bytes);
		}
		catch (IOException e) {
			throw new FileProblem("Cannot write '" + out + "': " + reason(e));
		}
		return summary;
	}

	private static String reason(IOException e) {
		if (e instanceof NoSuchFileException) {
			return "the file or folder does not exist";
		}
		if (e instanceof AccessDeniedException) {
			return "no permission";
		}
		return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
	}

	private static boolean confirmOverwrite(CommandContext context, Path out) {
		try {
			String answer = context.inputReader().readInput("'" + out + "' already exists. Overwrite? (y/N) ");
			return answer != null && (answer.trim().equalsIgnoreCase("y") || answer.trim().equalsIgnoreCase("yes"));
		}
		catch (Exception e) {
			return false;
		}
	}

	private static class FileProblem extends RuntimeException {

		FileProblem(String message) {
			super(message);
		}
	}
}
