package org.jskat.telemetry;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Append-only CSV logger for finished Skat games.
 * Writes ;-separated lines (German Excel friendly).
 */
public final class GameCsvLogger {
    private static final String DEFAULT_DIR =
            System.getProperty("user.home") + File.separator + ".jskat" + File.separator + "export";
    private static final String FILE_NAME = "games.csv";
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private GameCsvLogger() {}

    public static void log(String tableName,
                           String gameType,
                           String declarer,
                           Integer bidValue,
                           Integer declarerScore,
                           Integer opponentScore,
                           Boolean won,
                           String gameValueText,
                           String declarerHand,
                           String skatFound,
                           String discards) {
        try {
            Path dir = Paths.get(DEFAULT_DIR);
            Files.createDirectories(dir);
            Path csv = dir.resolve(FILE_NAME);
            boolean newFile = Files.notExists(csv);

            try (BufferedWriter w = Files.newBufferedWriter(csv,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {

                if (newFile) {
                    w.write(String.join(";", new String[]{
                            "timestamp","table","game_type","declarer","bid",
                            "declarer_score","opponent_score","won","game_value",
                            "declarer_hand_10","skat_found_2","discards_2"
                    }));
                    w.newLine();
                }
                String line = String.join(";", new String[]{
                        TS.format(LocalDateTime.now()),
                        s(tableName),
                        s(gameType),
                        s(declarer),
                        s(n(decl(bidValue))),
                        s(n(decl(declarerScore))),
                        s(n(decl(opponentScore))),
                        s(won == null ? "" : (won ? "1" : "0")),
                        s(gameValueText),
                        s(declarerHand),
                        s(skatFound),
                        s(discards)
                });
                w.write(line);
                w.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Integer decl(Integer i) { return i; } // just to allow n(null)
    private static String n(Integer i) { return i == null ? "" : Integer.toString(i); }
    private static String s(String v) {
        if (v == null) return "";
        return v.replace(";", ",").trim();
    }
}
