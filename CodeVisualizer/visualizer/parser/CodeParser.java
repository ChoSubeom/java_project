package visualizer.parser;

import visualizer.model.ClassNode;
import visualizer.model.RelationshipEdge;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CodeParser {

    private static final Pattern CLASS_PATTERN = Pattern.compile(
            "(?:public|private|protected)?\\s*(?:abstract|final)?\\s*(class|interface)\\s+([A-Za-z0-9_]+)\\b");

    private static final Pattern METHOD_PATTERN = Pattern.compile(
            "(?:public|private|protected|static|abstract|final|native|synchronized|strictfp)?\\s*(?:<[A-Za-z0-9_,\\s<>]+>\\s*)?([A-Za-z0-9_<>\\s\\[\\]]+)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(");

    private static final String HAS_A = ".*\\b%s\\b(\\[\\])?\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s*(=[^;]*)?;";
    private static final String USES_NEW = ".*\\bnew\\s+%s\\s*\\(.*";
    private static final String USES_VAR = ".*\\b%s\\b(\\[\\])?\\s+[a-zA-Z_][a-zA-Z0-9_]*\\s*(=[^;]*)?;";

    enum State {
        OUT, CLASS, METHOD
    }

    public static class ParseResult {

        public List<ClassNode> nodes;
        public List<RelationshipEdge> edges;
        public Map<String, ClassNode> nodeMap;

        public ParseResult(List<ClassNode> n, List<RelationshipEdge> e, Map<String, ClassNode> nm) {
            nodes = n;
            edges = e;
            nodeMap = nm;
        }
    }

    public ParseResult parseDirectory(File dir, int w, int h) throws IOException {
        Map<String, ClassNode> nodes = new HashMap<>();
        List<RelationshipEdge> edges = new ArrayList<>();
        List<File> files = findJavaFiles(dir);

        for (File f : files) {
            String name = findClassName(f);
            if (name != null)
                nodes.put(name, new ClassNode(name, 0, 0, f, countMethods(f, name)));
        }

        if (nodes.isEmpty())
            return new ParseResult(new ArrayList<>(), new ArrayList<>(), new HashMap<>());

        int cx = w / 2, cy = h / 2;
        int totalR = nodes.values().stream().mapToInt(ClassNode::getModelRadius).sum();
        double baseR = Math.max(Math.max(w, h) / 3.0, totalR / Math.PI);
        int i = 0;

        List<ClassNode> sorted = new ArrayList<>(nodes.values());
        sorted.sort(Comparator.comparing(n -> n.name));

        for (ClassNode n : sorted) {
            double a = 2 * Math.PI * i++ / nodes.size();
            n.x = cx + (int) (baseR * Math.cos(a));
            n.y = cy + (int) (baseR * Math.sin(a));
        }

        for (File f : files) {
            String cur = findClassName(f);
            ClassNode from = nodes.get(cur);
            if (from == null)
                continue;

            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                Stack<State> stack = new Stack<>();
                stack.push(State.OUT);
                int depth = 0;

                while ((line = br.readLine()) != null) {
                    String clean = line.split("//")[0];

                    if (clean.contains("{")) {
                        if (stack.peek() == State.OUT && CLASS_PATTERN.matcher(clean).find())
                            stack.push(State.CLASS);
                        else if (stack.peek() == State.CLASS && METHOD_PATTERN.matcher(clean).find())
                            stack.push(State.METHOD);
                        else
                            stack.push(stack.peek());
                        depth++;
                    }

                    if (clean.contains("}")) {
                        if (!stack.isEmpty())
                            stack.pop();
                        depth--;
                    }

                    if (stack.isEmpty())
                        stack.push(State.OUT);

                    State state = stack.peek();
                    clean = clean.trim();

                    if (clean.isEmpty())
                        continue;

                    for (String target : nodes.keySet()) {
                        if (target.equals(cur))
                            continue;

                        ClassNode to = nodes.get(target);
                        if (to == null)
                            continue;

                        boolean isExtImpl = false;

                        if (state == State.CLASS && depth == 1) {
                            if (Pattern.matches(".*\\sextends\\s+" + target + "\\b.*", clean)) {
                                edges.add(new RelationshipEdge(from, to, "extends"));
                                isExtImpl = true;
                            } else if (Pattern.matches(".*\\simplements\\s+.*\\b" + target + "\\b.*", clean)) {
                                edges.add(new RelationshipEdge(from, to, "implements"));
                                isExtImpl = true;
                            }
                        }

                        if (!isExtImpl) {
                            if (state == State.CLASS && depth == 1
                                    && Pattern.matches(String.format(HAS_A, target), clean))
                                edges.add(new RelationshipEdge(from, to, "has-a"));

                            if (Pattern.matches(String.format(USES_NEW, target), clean))
                                edges.add(new RelationshipEdge(from, to, "uses"));

                            if (state == State.METHOD) {
                                if (Pattern.matches(String.format(USES_VAR, target), clean))
                                    edges.add(new RelationshipEdge(from, to, "uses"));

                                if (METHOD_PATTERN.matcher(clean).find()
                                        && clean.substring(clean.indexOf('(')).contains(target))
                                    edges.add(new RelationshipEdge(from, to, "uses"));
                            }
                        }
                    }
                }
            }
        }

        return new ParseResult(new ArrayList<>(nodes.values()), new ArrayList<>(new HashSet<>(edges)), nodes);
    }

    private static List<File> findJavaFiles(File d) {
        List<File> l = new ArrayList<>();
        File[] fs = d.listFiles();

        if (fs != null)
            for (File f : fs) {
                if (f.isDirectory())
                    l.addAll(findJavaFiles(f));
                else if (f.getName().endsWith(".java"))
                    l.add(f);
            }

        return l;
    }

    private static String findClassName(File f) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String l;
            while ((l = br.readLine()) != null) {
                Matcher m = CLASS_PATTERN.matcher(l);
                if (m.find())
                    return m.group(2);
            }
        }
        return null;
    }

    private static int countMethods(File f, String cn) throws IOException {
        int c = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String l;
            while ((l = br.readLine()) != null) {
                Matcher m = METHOD_PATTERN.matcher(l.split("//")[0].trim());
                if (m.find()) {
                    String mn = m.group(2);
                    if (mn != null && !mn.equals(cn))
                        c++;
                }
            }
        }
        return c;
    }
}