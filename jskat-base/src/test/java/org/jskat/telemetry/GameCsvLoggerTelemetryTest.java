package org.jskat.telemetry;

import com.google.common.eventbus.EventBus;
import org.jskat.JSkatOptions;
import org.jskat.ai.AbstractAIPlayer;
import org.jskat.control.JSkatEventBus;
import org.jskat.control.SkatGame;
import org.jskat.data.GameAnnouncement;
import org.jskat.data.GameContract;
import org.jskat.gui.UnitTestView;
import org.jskat.util.Card;
import org.jskat.util.CardDeck;
import org.jskat.util.CardList;
import org.jskat.util.GameType;
import org.jskat.util.GameVariant;
import org.jskat.util.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

import static org.assertj.core.api.Assertions.assertThat;

class GameCsvLoggerTelemetryTest {

    private static final String TABLE_NAME = "telemetry-table";

    @TempDir
    Path tempDir;

    private String originalUserHome;

    @BeforeEach
    void setUp() {
        originalUserHome = System.getProperty("user.home");
        System.setProperty("user.home", tempDir.toString());
        JSkatOptions.instance().resetToDefault();
        JSkatEventBus.TABLE_EVENT_BUSSES.put(TABLE_NAME, new EventBus());
    }

    @AfterEach
    void tearDown() {
        if (originalUserHome != null) {
            System.setProperty("user.home", originalUserHome);
        }
        JSkatEventBus.TABLE_EVENT_BUSSES.remove(TABLE_NAME);
    }

    @Test
    void logsCardDetailsForSkatPickup() throws Exception {
        TelemetryTestPlayer foreHand = new TelemetryTestPlayer()
                .pickUpSkat(true)
                .discards(Card.C7, Card.C8)
                .contract(new GameContract(GameType.GRAND));
        TelemetryTestPlayer middleHand = new TelemetryTestPlayer();
        TelemetryTestPlayer rearHand = new TelemetryTestPlayer();

        SkatGame game = new SkatGame(TABLE_NAME, GameVariant.STANDARD, foreHand, middleHand, rearHand);
        game.setView(new UnitTestView());

        CardDeck deck = new CardDeck(
                "CJ CA CK CQ C9 C8 C7 SA SK SQ",
                "SJ ST S9 S8 S7 HA HK HQ H9 H8",
                "HJ HT H7 DA DK DQ D9 D8 DJ DT",
                "CT D7");
        game.setCardDeck(deck);
        game.dealCards();
        game.setDeclarer(Player.FOREHAND);

        invoke(game, "setActivePlayer", new Class[]{Player.class}, Player.FOREHAND);
        invoke(game, "discarding");

        game.setGameAnnouncement(new GameAnnouncement(new GameContract(GameType.GRAND), CardList.of(Card.C7, Card.C8)));
        invoke(game, "calculateGameValue");

        Path csv = csvPath();
        List<String> lines = Files.readAllLines(csv);
        assertThat(lines).hasSize(2);

        String header = lines.get(0);
        assertThat(header).isEqualTo("timestamp;table;game_type;declarer;bid;declarer_score;opponent_score;won;game_value;declarer_hand_10;skat_found_2;discards_2");

        String[] columns = lines.get(1).split(";");
        assertThat(columns).hasSize(12);
        assertThat(columns[9]).isEqualTo(cardsAsCsv(Card.CJ, Card.CA, Card.CK, Card.CQ, Card.C9, Card.C8, Card.C7, Card.SA, Card.SK, Card.SQ));
        assertThat(columns[10]).isEqualTo(cardsAsCsv(Card.CT, Card.D7));
        assertThat(columns[11]).isEqualTo(cardsAsCsv(Card.C7, Card.C8));
    }

    @Test
    void logsHandGameWithoutDiscards() throws Exception {
        TelemetryTestPlayer foreHand = new TelemetryTestPlayer()
                .contract(new GameContract(GameType.GRAND, true));
        TelemetryTestPlayer middleHand = new TelemetryTestPlayer();
        TelemetryTestPlayer rearHand = new TelemetryTestPlayer();

        SkatGame game = new SkatGame(TABLE_NAME, GameVariant.STANDARD, foreHand, middleHand, rearHand);
        game.setView(new UnitTestView());

        CardDeck deck = new CardDeck(
                "CJ CA CK CQ C9 C8 C7 SA SK SQ",
                "SJ ST S9 S8 S7 HA HK HQ H9 H8",
                "HJ HT H7 DA DK DQ D9 D8 DJ DT",
                "CT D7");
        game.setCardDeck(deck);
        game.dealCards();
        game.setDeclarer(Player.FOREHAND);

        game.setGameAnnouncement(new GameAnnouncement(new GameContract(GameType.GRAND, true)));
        invoke(game, "calculateGameValue");

        Path csv = csvPath();
        List<String> lines = Files.readAllLines(csv);
        assertThat(lines).hasSize(2);

        String[] columns = lines.get(1).split(";");
        assertThat(columns).hasSize(12);
        assertThat(columns[9]).isEqualTo(cardsAsCsv(Card.CJ, Card.CA, Card.CK, Card.CQ, Card.C9, Card.C8, Card.C7, Card.SA, Card.SK, Card.SQ));
        assertThat(columns[10]).isEqualTo(cardsAsCsv(Card.CT, Card.D7));
        assertThat(columns[11]).isEmpty();
    }

    @Test
    void headerContainsNewColumns() throws IOException {
        GameCsvLogger.log(
                "table",
                "type",
                "declarer",
                18,
                61,
                59,
                Boolean.TRUE,
                "value",
                "hand",
                "skat",
                "disc");

        Path csv = csvPath();
        List<String> lines = Files.readAllLines(csv);
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0)).isEqualTo("timestamp;table;game_type;declarer;bid;declarer_score;opponent_score;won;game_value;declarer_hand_10;skat_found_2;discards_2");
        assertThat(lines.get(1).split(";")).hasSize(12);
    }

    private Path csvPath() {
        return tempDir.resolve(".jskat").resolve("export").resolve("games.csv");
    }

    private static void invoke(Object target, String method) throws Exception {
        invoke(target, method, new Class<?>[0]);
    }

    private static void invoke(Object target, String method, Class<?>[] parameterTypes, Object... args) throws Exception {
        Method m = target.getClass().getDeclaredMethod(method, parameterTypes);
        m.setAccessible(true);
        m.invoke(target, args);
    }

    private static String cardsAsCsv(Card... cards) {
        StringBuilder sb = new StringBuilder();
        for (Card card : cards) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(card.toString());
        }
        return sb.toString();
    }

    private static final class TelemetryTestPlayer extends AbstractAIPlayer {

        private boolean pickUpSkat;
        private CardList discardCards = CardList.empty();
        private GameContract contract = new GameContract(GameType.GRAND);
        private final Queue<Card> cardsToPlay = new ArrayDeque<>();
        private int bidValue = -1;
        private boolean holdBid;

        TelemetryTestPlayer pickUpSkat(boolean value) {
            this.pickUpSkat = value;
            return this;
        }

        TelemetryTestPlayer discards(Card... cards) {
            this.discardCards = CardList.of(cards);
            return this;
        }

        TelemetryTestPlayer contract(GameContract contract) {
            this.contract = contract;
            return this;
        }

        TelemetryTestPlayer plays(Card... cards) {
            cardsToPlay.addAll(Arrays.asList(cards));
            return this;
        }

        @Override
        public void prepareForNewGame() {
        }

        @Override
        public void finalizeGame() {
        }

        @Override
        public int bidMore(int nextBidValue) {
            return bidValue;
        }

        @Override
        public boolean holdBid(int currBidValue) {
            return holdBid;
        }

        @Override
        public boolean pickUpSkat() {
            return pickUpSkat;
        }

        @Override
        protected CardList getCardsToDiscard() {
            return discardCards.getImmutableCopy();
        }

        @Override
        public GameContract announceGame() {
            return contract;
        }

        @Override
        public Card playCard() {
            if (!cardsToPlay.isEmpty()) {
                return cardsToPlay.poll();
            }
            if (knowledge.getOwnCards().isEmpty()) {
                return Card.C7;
            }
            return knowledge.getOwnCards().get(0);
        }

        @Override
        public void startGame() {
        }

        @Override
        public boolean callContra() {
            return false;
        }

        @Override
        public boolean callRe() {
            return false;
        }

        @Override
        public boolean playGrandHand() {
            return false;
        }
    }
}

