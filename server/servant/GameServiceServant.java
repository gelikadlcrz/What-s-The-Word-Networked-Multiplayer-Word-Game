package servant;

import common.exceptions.InvalidInputException;
import common.model.game.GuessResult;
import common.services.game.GameServicePOA;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;

public class GameServiceServant extends GameServicePOA {
    private PlayerServiceServant playerService;
    private List<String> allWords; // master word list loaded from file once
    private Map<Integer, Set<String>> usedWordsPerGame; // game_id -> used words in that game
    private Random random;

    public GameServiceServant(PlayerServiceServant playerService) {
        this.playerService = playerService;
        this.allWords = new ArrayList<>();
        this.usedWordsPerGame = new HashMap<>();
        this.random = new Random();
        loadWordsFromFile("server/txt/words.txt");
    }
    public GameServiceServant() {
        this.playerService = playerService;
        this.allWords = new ArrayList<>();
        this.usedWordsPerGame = new HashMap<>();
        this.random = new Random();
        loadWordsFromFile("server/txt/words.txt");
    }

    private void loadWordsFromFile(String filename) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String word;
            while ((word = reader.readLine()) != null) {
                word = word.trim().toUpperCase();
                if (!word.isEmpty()) {
                    allWords.add(word);
                }
            }
            System.out.println("[INIT] Loaded " + allWords.size() + " total words from file.");
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to load words: " + e.getMessage());
        }
    }

    // Select a unique word for this specific game_id
    public String getNextUniqueWord(int gameId) {
        // Get or create the set of used words for this game
        Set<String> usedWords = usedWordsPerGame.computeIfAbsent(gameId, id -> new HashSet<>());

        // Build a list of available words not yet used in this game
        List<String> availableWords = new ArrayList<>();
        for (String word : allWords) {
            if (!usedWords.contains(word)) {
                availableWords.add(word);
            }
        }

        if (availableWords.isEmpty()) {
            throw new IllegalStateException("No more unique words available for game " + gameId);
        }

        // Pick a random word and mark it as used
        String selectedWord = availableWords.get(random.nextInt(availableWords.size()));
        usedWords.add(selectedWord);
        return selectedWord;
    }

    @Override
    public GuessResult makeGuess(int game_id, int player_id, String letterGuess) throws InvalidInputException {
        return playerService.onLetterGuess(game_id,player_id,letterGuess);
    }

    @Override
    public boolean leaveGame(int game_id, int player_id) {
        System.out.println("\n[LEAVE GAME] Player " + player_id + " attempting to leave game/lobby");

        try {
            playerService.leaveGameInternal(game_id, player_id);
            System.out.println("[LEAVE GAME] Player " + player_id + " successfully left the game.");
            return true;
        } catch (Exception e) {
            System.err.println("[LEAVE GAME] Error when player " + player_id + " tried to leave game " + game_id + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public void notifyRoundEnd(int game_id, int round) {
        playerService.onRoundEnd(game_id, round);
    }

    @Override
    public void notifyRoundWin(int game_id, int player_id) {
        playerService.onRoundWin(game_id, player_id);
    }

    @Override
    public void notifyRoundStart(int game_id, int player_id) {

    }
}
