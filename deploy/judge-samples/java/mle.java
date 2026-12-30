public class Main {
    public static void main(String[] args) {
        byte[] data = new byte[300 * 1024 * 1024];
        data[0] = 1;
        System.out.println(data.length);
    }
}
