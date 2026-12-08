public class PlaylistManager {
    
    private double[] songChances;
    private int[] songLengths;
    private boolean allowConsecutives;
    private int lastSong;
    private double totalChances;
    
    public PlaylistManager(int[] songLengthList, double[] songChanceList, boolean consecutivity) {
        allowConsecutives = consecutivity;
        songChances = songChanceList;
        songLengths = songLengthList;
        lastSong = -1;
        totalChances = 0.0;
    }
    
    public void sumChances() {
        for (int i = 0; i < songChances.length; i++) {
            totalChances += songChances[i];
        }
    }
    
    public void rollSong() {
        double roll = totalChances * Math.random();
        int num = lastSong;
        do {
            for (int i = 0; i < songChances.length; i++) {
                if (roll < songChances[i]) {
                    num = i;
                    roll += totalChances;
                } else {
                    roll -= songChances[i];
                }
            }
        } while (num == lastSong && !allowConsecutives);
        lastSong = num;
    }
    
    public int returnSongLength() {
        return songLengths[lastSong];
    }

    public int returnSongIndex() {
        return lastSong;
    }
    
    public void createUI(int currentSecond) {
        System.out.print("\033[1F\033[2K");
        System.out.flush();
        System.out.print(minuteConverter(currentSecond));
        for (int i = 0; i < currentSecond * 30 / returnSongLength(); i++) {
            System.out.print("\u2500");
        }
        System.out.print("\u00B7");
        for (int i = currentSecond * 30 / returnSongLength(); i < 30; i++) {
            System.out.print(" ");
        }
        System.out.println(minuteConverter(returnSongLength()));
    }

    public static String minuteConverter(int seconds) {
        if (seconds % 60 < 10) {
            return (seconds / 60) + ":0" + (seconds % 60);
        }
        return (seconds / 60) + ":" + (seconds % 60);
    }

    public static void printDivider(int num) {
        for (int i = 1; i <= num; i++) {
            System.out.print("\u2500");
        }
        System.out.println();
    }
}