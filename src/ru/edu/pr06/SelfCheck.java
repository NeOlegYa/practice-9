package ru.edu.pr06;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class SelfCheck {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        System.out.println("=== UNIT CHECKS ===");
        runUnitChecks();

        System.out.println("\n=== DATA-DRIVEN: data/sample.csv ===");
        runDataDriven(Path.of("data", "sample.csv"));

        if (args.length > 0 && args[0].equals("interactive")) {
            runInteractive();
        }

        System.out.println("\n===== RESULT: passed=" + passed + ", failed=" + failed + " =====");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runUnitChecks() {
        StockItem item = new StockItem("A1", "Test", Category.COMPUTER, 10);
        check("StockItem: increase", () -> {
            item.increase(5);
            return item.getQuantity() == 15;
        });
        check("StockItem: decrease", () -> {
            item.decrease(3);
            return item.getQuantity() == 12;
        });
        checkThrows("StockItem: decrease below zero", () -> item.decrease(100));
        checkThrows("StockItem: increase non-positive", () -> item.increase(0));

        Warehouse w1 = new Warehouse();
        check("addItem: single", () -> {
            w1.addItem(new StockItem("B1", "Keyboard", Category.PERIPHERAL, 20));
            return w1.size() == 1;
        });
        checkThrows("addItem: duplicate code", () ->
            w1.addItem(new StockItem("B1", "Other", Category.NETWORK, 5)));
        checkThrows("addItem: null", () -> w1.addItem(null));

        Warehouse w2 = new Warehouse();
        w2.addItem(new StockItem("C1", "Monitor", Category.DISPLAY, 5));
        check("receive: increases", () -> {
            w2.receive("C1", 10);
            return w2.findByCategory(Category.DISPLAY).get(0).getQuantity() == 15;
        });
        checkThrows("receive: unknown code", () -> w2.receive("ZZZ", 1));
        check("receive: logs movement", () -> w2.getMovements().size() == 1);

        Warehouse w3 = new Warehouse();
        w3.addItem(new StockItem("D1", "Notebook", Category.COMPUTER, 20));
        check("issue: decreases", () -> {
            w3.issue("D1", 5);
            return w3.findByCategory(Category.COMPUTER).get(0).getQuantity() == 15;
        });
        checkThrows("issue: unknown code", () -> w3.issue("ZZZ", 1));
        checkThrows("issue: below zero", () -> w3.issue("D1", 1000));

        Warehouse w4 = new Warehouse();
        w4.addItem(new StockItem("E1", "PC1", Category.COMPUTER, 1));
        w4.addItem(new StockItem("E2", "PC2", Category.COMPUTER, 2));
        w4.addItem(new StockItem("E3", "Mon", Category.DISPLAY, 3));
        check("findByCategory: filters", () ->
            w4.findByCategory(Category.COMPUTER).size() == 2);
        check("findByCategory: empty", () ->
            w4.findByCategory(Category.NETWORK).isEmpty());
        check("findByCategory: returns copy", () -> {
            List<StockItem> list = w4.findByCategory(Category.COMPUTER);
            list.clear();
            return w4.findByCategory(Category.COMPUTER).size() == 2;
        });

        Warehouse w5 = new Warehouse();
        w5.addItem(new StockItem("F1", "PC1", Category.COMPUTER, 5));
        w5.addItem(new StockItem("F2", "PC2", Category.COMPUTER, 7));
        w5.addItem(new StockItem("F3", "Mon", Category.DISPLAY, 3));
        check("totalsByCategory: sum", () -> {
            Map<Category, Integer> t = w5.totalsByCategory();
            return t.get(Category.COMPUTER) == 12 && t.get(Category.DISPLAY) == 3;
        });
        check("totalsByCategory: missing category", () -> {
            Map<Category, Integer> t = w5.totalsByCategory();
            return !t.containsKey(Category.NETWORK);
        });

        Warehouse w6 = new Warehouse();
        w6.addItem(new StockItem("G1", "Low", Category.PERIPHERAL, 2));
        w6.addItem(new StockItem("G2", "High", Category.PERIPHERAL, 10));
        check("variant1: addLowStockItems", () ->
            w6.addLowStockItems(5).size() == 1);
        checkThrows("variant1: issue below reserve", () ->
            w6.issue("G1", 1));
    }

    private static void runDataDriven(Path csv) throws IOException {
        if (!Files.exists(csv)) {
            System.out.println("[data-driven] file not found: " + csv);
            failed++;
            return;
        }
        List<String> lines = Files.readAllLines(csv);
        Warehouse w = new Warehouse();
        int lineNo = 0;
        for (String raw : lines) {
            lineNo++;
            if (lineNo == 1 || raw.isBlank()) continue;
            String[] p = raw.split(";", -1);
            if (p.length < 4) {
                report(false, "line " + lineNo, "not enough columns");
                continue;
            }
            String code = p[0], name = p[1], catStr = p[2], qtyStr = p[3];
            String expected = p.length >= 5 ? p[4] : "";
            try {
                Category cat = Category.valueOf(catStr);
                int qty = Integer.parseInt(qtyStr);
                w.addItem(new StockItem(code, name, cat, qty));
                if (expected.startsWith("OK:qty=")) {
                    int expQty = Integer.parseInt(expected.substring("OK:qty=".length()));
                    boolean ok = false;
                    for (StockItem si : w.findByCategory(cat)) {
                        if (si.getCode().equals(code) && si.getQuantity() == expQty) {
                            ok = true;
                            break;
                        }
                    }
                    report(ok, "line " + lineNo + " add " + code, expected);
                } else {
                    report(true, "line " + lineNo + " add " + code, expected);
                }
            } catch (IllegalArgumentException e) {
                if (expected.startsWith("SKIP:")) {
                    report(true, "line " + lineNo + " skip " + code + " (" + e.getMessage() + ")", expected);
                } else {
                    report(false, "line " + lineNo + " unexpected error: " + e.getMessage(), expected);
                }
            }
        }
    }

    private static void runInteractive() {
        System.out.println("\n=== Interactive mode ===");
        System.out.println("Commands: add <code> <name> <category> <qty> | receive <code> <qty> |");
        System.out.println("          issue <code> <qty> | find <category> | totals | exit");
        Warehouse w = new Warehouse();
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            if (!sc.hasNextLine()) break;
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            if (line.equals("exit")) break;
            String[] a = line.split("\\s+");
            try {
                switch (a[0]) {
                    case "add" -> {
                        Category c = Category.valueOf(a[3]);
                        w.addItem(new StockItem(a[1], a[2], c, Integer.parseInt(a[4])));
                        System.out.println("OK");
                    }
                    case "receive" -> {
                        w.receive(a[1], Integer.parseInt(a[2]));
                        System.out.println("OK");
                    }
                    case "issue" -> {
                        w.issue(a[1], Integer.parseInt(a[2]));
                        System.out.println("OK");
                    }
                    case "find" -> {
                        Category c = Category.valueOf(a[1]);
                        for (StockItem si : w.findByCategory(c)) {
                            System.out.println(si);
                        }
                    }
                    case "totals" -> {
                        for (Map.Entry<Category, Integer> e : w.totalsByCategory().entrySet()) {
                            System.out.println(e.getKey() + " = " + e.getValue());
                        }
                    }
                    default -> System.out.println("unknown command: " + a[0]);
                }
            } catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }
        System.out.println("bye");
    }

    private static void check(String name, CheckBody body) {
        try {
            boolean ok = body.run();
            report(ok, name, ok ? "OK" : "false");
        } catch (Exception e) {
            report(false, name, "exception: " + e.getMessage());
        }
    }

    private static void checkThrows(String name, Runnable body) {
        try {
            body.run();
            report(false, name, "expected exception, none thrown");
        } catch (IllegalArgumentException | NullPointerException e) {
            report(true, name, "threw as expected: " + e.getMessage());
        }
    }

    private static void report(boolean ok, String name, String detail) {
        if (ok) {
            passed++;
            System.out.println("[PASS] " + name + " — " + detail);
        } else {
            failed++;
            System.out.println("[FAIL] " + name + " — " + detail);
        }
    }

    @FunctionalInterface
    interface CheckBody { boolean run() throws Exception; }
}