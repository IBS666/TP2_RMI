import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

class WordGuessImpl extends UnicastRemoteObject implements WordGuess {
    private static final int TOTAL_ROUNDS = 10;
    private static final int WAIT_TIME = 60000; // 60 secondes

    private String[] words;
    private String[] hints;
    private char[][] matrix;
    private String[] suffixes; // Stocker les suffixes (C ou S) pour chaque ligne
    private Map<String, Integer> scores;
    private Set<String> players;
    private int currentRound;
    private boolean gameRunning;
    private Map<String, String> roundAnswers;
    private Map<String, Boolean> hasAnswered;
    private String currentWinner;
    private long roundStartTime;
    private Object roundLock = new Object();

    public WordGuessImpl() throws RemoteException {
        super();
        matrix = new char[10][10];
        suffixes = new String[10]; // Initialiser le tableau des suffixes
        scores = new ConcurrentHashMap<>();
        players = ConcurrentHashMap.newKeySet();
        roundAnswers = new ConcurrentHashMap<>();
        hasAnswered = new ConcurrentHashMap<>();
        currentRound = -1;
        gameRunning = false;

        for (int i = 0; i < 10; i++) {
            Arrays.fill(matrix[i], '_');
            suffixes[i] = ""; // Pas de suffixe par défaut
        }

        loadWords();
        loadHints();
    }

    private void loadWords() {
        try {
            words = new String[TOTAL_ROUNDS];
            BufferedReader reader = new BufferedReader(new FileReader("words.txt"));
            for (int i = 0; i < TOTAL_ROUNDS; i++) {
                String line = reader.readLine();
                if (line != null) {
                    words[i] = line.trim().toLowerCase();
                } else {
                    words[i] = "defaultword";
                }
            }
            reader.close();
        } catch (IOException e) {
            System.err.println("Erreur chargement mots: " + e.getMessage());
            words = new String[TOTAL_ROUNDS];
            Arrays.fill(words, "testmotdix");
        }
    }

    private void loadHints() {
        try {
            hints = new String[TOTAL_ROUNDS];
            BufferedReader reader = new BufferedReader(new FileReader("indices.txt"));
            for (int i = 0; i < TOTAL_ROUNDS; i++) {
                String line = reader.readLine();
                if (line != null) {
                    hints[i] = line.trim();
                } else {
                    hints[i] = "??????????";
                }
            }
            reader.close();
        } catch (IOException e) {
            System.err.println("Erreur chargement indices: " + e.getMessage());
            hints = new String[TOTAL_ROUNDS];
            Arrays.fill(hints, "??????????");
        }
    }

    @Override
    public synchronized String getMatrix() throws RemoteException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(String.format("%02d | ", i));
            for (int j = 0; j < 10; j++) {
                sb.append(matrix[i][j]);
            }
            // Ajouter le suffixe s'il existe
            if (!suffixes[i].isEmpty()) {
                sb.append(" ").append(suffixes[i]);
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    @Override
    public synchronized void registerPlayer(String pseudo) throws RemoteException {
        if (!players.contains(pseudo)) {
            players.add(pseudo);
            scores.put(pseudo, 0);
            hasAnswered.put(pseudo, false);
            System.out.println("Joueur " + pseudo + " enregistre");
        }
    }

    @Override
    public synchronized void proposeWord(String pseudo, String word) throws RemoteException {
        if (currentRound < 0 || currentRound >= TOTAL_ROUNDS) {
            return;
        }

        synchronized (roundLock) {
            if (hasAnswered.getOrDefault(pseudo, false)) {
                return;
            }

            hasAnswered.put(pseudo, true);
            roundAnswers.put(pseudo, word.toLowerCase());

            System.out.println(pseudo + " a propose: " + word);

            if (word.toLowerCase().equals(words[currentRound]) && currentWinner == null) {
                currentWinner = pseudo;
                System.out.println(pseudo + " a trouve le mot!");
            }
        }
    }

    @Override
    public synchronized String getScores() throws RemoteException {
        return scores.toString();
    }

    public String getCurrentHint() {
        if (currentRound >= 0 && currentRound < TOTAL_ROUNDS) {
            return hints[currentRound];
        }
        return "";
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public boolean isGameRunning() {
        return gameRunning;
    }

    public void startGame() {
        gameRunning = true;

        for (currentRound = 0; currentRound < TOTAL_ROUNDS && gameRunning; currentRound++) {
            playRound(currentRound);
        }

        endGame();
    }

    private void playRound(int round) {
        synchronized (roundLock) {
            currentWinner = null;
            roundAnswers.clear();
            for (String player : players) {
                hasAnswered.put(player, false);
            }
        }

        System.out.println("\n=== MANCHE " + round + " ===");
        System.out.println("Mot a trouver: " + words[round]);
        System.out.println("Indice: " + hints[round]);

        roundStartTime = System.currentTimeMillis();

        while (System.currentTimeMillis() - roundStartTime < WAIT_TIME) {
            synchronized (roundLock) {
                if (currentWinner != null) {
                    break;
                }

                boolean allAnswered = true;
                for (String player : players) {
                    if (!hasAnswered.getOrDefault(player, false)) {
                        allAnswered = false;
                        break;
                    }
                }
                if (allAnswered && players.size() > 0) {
                    break;
                }
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        synchronized (this) {
            if (currentWinner != null) {
                revealWord(round, words[round]);
                suffixes[round] = "C"; // Ajouter le suffixe C
                scores.put(currentWinner, scores.getOrDefault(currentWinner, 0) + 1);
                System.out.println("Gagnant: " + currentWinner);
            } else {
                revealWord(round, words[round]);
                suffixes[round] = "S"; // Ajouter le suffixe S
                System.out.println("Aucun gagnant - mot revele avec suffixe S");
            }
        }

        System.out.println("Scores actuels: " + scores);

        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void revealWord(int round, String word) {
        // Remplir la ligne avec le mot (10 caractères exactement)
        for (int i = 0; i < 10 && i < word.length(); i++) {
            matrix[round][i] = word.charAt(i);
        }
    }

    private void endGame() {
        gameRunning = false;
        System.out.println("\n=== FIN DE PARTIE ===");
        System.out.println("Scores finaux: " + scores);
        System.out.println("\nMatrice finale:");
        try {
            System.out.println(getMatrix());
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }
}