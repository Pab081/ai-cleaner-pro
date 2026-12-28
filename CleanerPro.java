import java.io.File;
import java.util.Scanner;

public class CleanerPro {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== AI Cleaner Pro (Java Edition) ===");
        System.out.print("स्कैन करने के लिए फ़ोल्डर का पाथ लिखें (जैसे . या /sdcard/Download): ");
        String path = scanner.nextLine();

        File folder = new File(path);
        if (!folder.exists() || !folder.isDirectory()) {
            System.out.println("❌ यह फ़ोल्डर मौजूद नहीं है।");
            return;
        }

        System.out.println("\n🔍 स्कैन शुरू हो रहा है: " + folder.getAbsolutePath());
        scanFolder(folder);
        System.out.println("\n✅ स्कैन पूरा हुआ!");
    }

    public static void scanFolder(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                if (file.list() != null && file.list().length == 0) {
                    System.out.println("📁 खाली फ़ोल्डर मिला: " + file.getAbsolutePath());
                } else {
                    scanFolder(file);
                }
            } else {
                String name = file.getName().toLowerCase();
                if (name.endsWith(".tmp") || name.endsWith(".log") || name.endsWith(".bak") || file.length() == 0) {
                    System.out.println("🗑️ जंक/खाली फाइल मिली: " + file.getName() + " (" + file.length() + " bytes)");
                }
            }
        }
    }
}
