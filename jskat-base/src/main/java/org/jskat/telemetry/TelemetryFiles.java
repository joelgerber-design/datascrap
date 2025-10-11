package org.jskat.telemetry;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

final class TelemetryFiles {
    static final Path BASE = Paths.get(System.getProperty("user.home"), ".jskat", "export", "training");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static void ensureDir() throws IOException { Files.createDirectories(BASE); }

    static void appendCSV(String name, String header, String line) {
        try {
            ensureDir();
            Path p = BASE.resolve(name);
            boolean newFile = Files.notExists(p);
            try (BufferedWriter w = Files.newBufferedWriter(p, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                if (newFile) { w.write(header); w.newLine(); }
                w.write(line); w.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static String now() { return TS.format(LocalDateTime.now()); }

    // -- CSV Header-Linien
    static final String H_SERIES      = "timestamp;series_id;table_name;ruleset;options_json;app_version";
    static final String H_GAMES       = "timestamp;series_id;game_id;variant;game_type;null_type;trump_suit;declarer;forehand;middlehand;rearhand;bid_max;hand;ouvert;schneider_ann;schwarz_ann;contra_called;re_called;won;base_value;multiplier;declarer_score;opponent_score;duration_ms;seed;ai_f;ai_m;ai_r";
    static final String H_HANDS       = "game_id;seat;cards";
    static final String H_SKAT        = "game_id;cards";
    static final String H_BIDDING     = "game_id;seq;seat;next_bid;action;announced_bid;time_ms";
    static final String H_ANNOUNCE    = "game_id;seat;contract;hand;ouvert;schneider_ann;schwarz_ann;null_type;time_ms";
    static final String H_DISCARD     = "game_id;declarer;took_skat;discard_1;discard_2;time_ms";
    static final String H_CONTRARE    = "game_id;seq;seat;call;phase;trick_no;time_ms";
    static final String H_TRICKS      = "game_id;trick_no;leader;led_suit;winning_seat;winning_card;points_in_trick;trump_on_trick";
    static final String H_PLAYS       = "game_id;trick_no;ply_idx;seat;card;led_suit;trump_suit;legal_cards_json;info_state_json;think_time_ms;reward_post";

    // -- Helfer
    static String j(Map<String, ?> map) {
        if (map == null || map.isEmpty()) return "{}";
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, ?> e : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(e.getKey().replace("\"","'")).append("\":");
            Object v = e.getValue();
            if (v == null) sb.append("null");
            else if (v instanceof Number || v instanceof Boolean) sb.append(v);
            else sb.append("\"").append(v.toString().replace("\"","'")).append("\"");
        }
        return sb.append("}").toString();
    }

    static String joinSemi(String... vals) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<vals.length;i++) {
            if (i>0) sb.append(';');
            sb.append(vals[i] == null ? "" : vals[i].replace(";",",").trim());
        }
        return sb.toString();
    }
}
