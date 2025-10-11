
package org.jskat.telemetry;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Lightweight telemetry writing CSV to:
 *   %USERPROFILE%\\.jskat\\export\\training\\decisions.csv
 *
 * This class is defensive: all I/O errors are swallowed to never break gameplay.
 */
public final class Telemetry {

    private static final Telemetry INSTANCE = new Telemetry();

    public static Telemetry get() {
        return INSTANCE;
    }

    private Telemetry() {}

    // ---- Decision telemetry --------------------------------------------------
    private final Decision decision = new Decision();

    public Decision decision() {
        return decision;
    }

    public static final class Decision {
        private static final String FILE = "decisions.csv";
        private static final String HEADER =
                "timestamp;table;phase;player;forehand;first_trick_card;legal_moves;chosen_card;score;extra";

        private Map<String, String> info;
        private List<String> legalMoves;

        /**
         * Start logging a decision
         */
        public void startDecision(String tableName, Map<String, String> info, List<String> legalMoves) {
            try {
                TelemetryFiles.ensureDir();
                this.info = info;
                this.legalMoves = (legalMoves == null) ? new ArrayList<>() : new ArrayList<>(legalMoves);
                final String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                final String line = TelemetryFiles.joinSemi(
                        ts,
                        safe(info != null && info.get("table") != null ? info.get("table") : tableName),
                        safe(val("phase")),
                        safe(val("player")),
                        safe(val("forehand")),
                        safe(val("first_trick_card")),
                        String.join(",", this.legalMoves),
                        "",         // chosen_card empty at start
                        "",         // score empty at start
                        toJsonLocal(info)
                );
                TelemetryFiles.appendCSV(FILE, HEADER, line);
            } catch (Throwable ignored) {
                // never fail the game on telemetry
            }
        }

        /**
         * Commit chosen card
         */
        public void commitChosenCard(String tableName, String card, double score) {
            try {
                TelemetryFiles.ensureDir();
                final String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                final String line = TelemetryFiles.joinSemi(
                        ts,
                        safe(tableName),
                        safe(val("phase")),
                        safe(val("player")),
                        safe(val("forehand")),
                        safe(val("first_trick_card")),
                        String.join(",", this.legalMoves == null ? List.of() : this.legalMoves),
                        safe(card),
                        Double.toString(score),
                        toJsonLocal(this.info)
                );
                TelemetryFiles.appendCSV(FILE, HEADER, line);
            } catch (Throwable ignored) {
                // never fail the game on telemetry
            } finally {
                this.info = null;
                this.legalMoves = null;
            }
        }

        private String val(String key) {
            return (this.info == null) ? "" : this.info.getOrDefault(key, "");
        }

        private static String safe(String s) {
            return s == null ? "" : s;
        }

        /**
         * Minimal JSON builder to avoid external deps and keep TelemetryFiles unchanged.
         * Escapes quotes and backslashes in keys/values.
         */
        private static String toJsonLocal(Map<String, String> map) {
            try {
                if (map == null || map.isEmpty()) return "{}";
                StringJoiner joiner = new StringJoiner(",", "{", "}");
                for (Map.Entry<String, String> e : map.entrySet()) {
                    String k = e.getKey();
                    String v = e.getValue();
                    if (k == null) continue;
                    if (v == null) v = "";
                    joiner.add("\"" + esc(k) + "\":\"" + esc(v) + "\"");
                }
                return joiner.toString();
            } catch (Throwable ignored) {
                return "{}";
            }
        }

        private static String esc(String s) {
            return s.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }
}
