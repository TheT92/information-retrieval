package com.tian.assignment1;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tian.assignment1.util.Utils;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.util.StringUtils;

public class Task1 {
    private static ObjectMapper objectMapper = new ObjectMapper();

    // plain text of each document before stemming
    private static List<String> originalContents = new ArrayList<>(2000);
    // The max frequency of a word over all words in a document
    private static List<Integer> maxFreq = new ArrayList<>(2000);
    // the TF of every single word in each document
    private static List<Map<String, Integer>> tfList = new ArrayList<>(2000);
    // for every single valid word, statistics in which documents it occurs
    private static Map<String, Set<Integer>> indices = new HashMap<>();
    // use parallel programming to minimize execution time
    private static ExecutorService executorService = Executors
            .newFixedThreadPool(Runtime.getRuntime().availableProcessors());

    // step 1, load documents from folder
    private static void loadDocs(String path) {
        try (InputStream inputStream = Task1.class.getClassLoader().getResourceAsStream(path)) {
            // load file from path
            if (inputStream == null)
                throw new IOException("File " + path + " not found");
            BufferedReader bfr = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            List<String> titleList = new ArrayList<>(2000);
            StringBuilder bufferedString = new StringBuilder();
            StringBuilder title = new StringBuilder();
            boolean titleFound = false;
            String s;

            // read each line of original file
            while ((s = bfr.readLine()) != null) {
                // there is a blank row after title, so when find black row, find title
                if (StringUtils.isNullOrEmpty(s)) {
                    titleFound = true;
                    continue;
                }
                if (s.trim().isEmpty()) {
                    titleFound = true;
                    continue;
                }
                // ignore "Document xxx", it's not valid content
                if (s.startsWith("Document ")) {
                    titleFound = false;
                    continue;
                } else if (s.equals(Utils.DIVIDER)) {
                    // when meet "******...", means has finished reading a document
                    // cache content in List originalContents
                    originalContents.add(bufferedString.toString());
                    bufferedString.setLength(0);
                    titleList.add(title.toString());
                    title.setLength(0);
                } else {
                    bufferedString.append(s);
                    bufferedString.append(" ");
                    if (!titleFound) {
                        title.append(title.length() == 0 ? s : " " + s);
                    }
                }
            }
            if (bufferedString.length() > 0) {
                originalContents.add(bufferedString.toString());
            }
            // Output document titles into json file followed by original order
            String titleOutputPath = "output/titles.json";
            createFolders(titleOutputPath);
            try (BufferedWriter bfw = new BufferedWriter(new FileWriter(titleOutputPath))) {
                objectMapper.writeValue(new File(titleOutputPath), titleList);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // step 2, calculate term frequency
    private static void calculateTF() {
        // stop words removal and stemming
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,lemma");
        StanfordCoreNLP stanfordCoreNLP = new StanfordCoreNLP(props);
        List<Future<Map<String, Integer>>> futures = new ArrayList<>(2000);

        // in each document, how many times has a word occur
        for (String content : originalContents) {
            futures.add(executorService.submit(() -> {
                CoreDocument document = new CoreDocument(content);
                stanfordCoreNLP.annotate(document);
                Map<String, Integer> map = new HashMap<>();
                for (CoreLabel label : document.tokens()) {
                    String word = label.lemma().toLowerCase();
                    if (!Utils.STOP_WORDS.contains(word)) {
                        if (word.endsWith(".") || word.endsWith(",")) {
                            word = word.substring(0, word.length() - 1);
                        }
                        map.put(word, map.getOrDefault(word, 0) + 1);
                    }
                }
                return map;
            }));
        }
        // cache the TF values in variable tfList
        // get the max frequency of each document
        for (Future<Map<String, Integer>> future : futures) {
            int max = 0;
            try {
                tfList.add(future.get());
                for (Integer i : future.get().values())
                    max = Math.max(max, i);
                maxFreq.add(max);
            } catch (InterruptedException | ExecutionException e) {
                e.printStackTrace();
            }
        }
        // write tfList into JSON file
        String path = "output/tf.json";
        createFolders(path);
        try (BufferedWriter bfw = new BufferedWriter(new FileWriter(path))) {
            objectMapper.writeValue(new File(path), tfList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // step 3, invert indexing
    private static void invertIndexing() {
        // for each word, statistics in which documents it has occur 
        for (int i = 0; i < tfList.size(); i++) {
            for (String key : tfList.get(i).keySet()) {
                if (!indices.containsKey(key)) {
                    indices.put(key, new HashSet<Integer>());
                }
                indices.get(key).add(i + 1);
            }
        }
        // write invert indexing result into JSON file
        String path = "output/invertIndexing.json";
        createFolders(path);
        try (BufferedWriter bfw = new BufferedWriter(new FileWriter(path))) {
            objectMapper.writeValue(new File(path), indices);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // step 4, calculate IDF
    private static void calculateIDF() {
        // idf = log(total number of documents 2000 / the number of documents where the word appears)
        Map<String, Double> idfMap = new HashMap<>();
        for (String key : indices.keySet()) {
            idfMap.put(key, Math.log10((double) 2000 / indices.get(key).size()));
        }
        // cache idf values in JSON file
        String path = "output/idf.json";
        createFolders(path);
        try (BufferedWriter bfw = new BufferedWriter(new FileWriter(path))) {
            objectMapper.writeValue(new File(path), idfMap);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // step 5, calculate TFIDF
    private static void calculateTFIDF() {
        // use parallel programming to minimize the exection time
        // for each word in each document, tfidf = tf * idf
        List<Future<Map<String, Double>>> future = new ArrayList<>(2000);
        for (int i = 0; i < tfList.size(); i++) {
            final int index = i;
            Map<String, Integer> temp = tfList.get(i);
            future.add(executorService.submit(() -> {
                Map<String, Double> map = new HashMap<>();
                for (String key : temp.keySet()) {
                    double tf = (double) temp.get(key) / maxFreq.get(index);
                    double idf = Math.log10((double) 2000 / indices.get(key).size());
                    Double result = tf * idf;
                    map.put(key, result);
                }
                return map;
            }));
        }
        List<Map<String, Double>> tfidf = new ArrayList<>();
        for (Future<Map<String, Double>> item : future) {
            try {
                tfidf.add(item.get());
            } catch (InterruptedException | ExecutionException e) {
                e.printStackTrace();
            }
        }
        executorService.shutdown();
        // cache tfidf result in JSON file
        String path = "output/tfidf.json";
        createFolders(path);
        try (BufferedWriter bfw = new BufferedWriter(new FileWriter(path))) {
            objectMapper.writeValue(new File(path), tfidf);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // common method, create folder
    private static void createFolders(String path) {
        String[] paths = path.split("/");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paths.length - 1; i++) {
            sb.append(i == 0 ? paths[i] : "/" + paths[i]);
            File file = new File(sb.toString());
            if (!file.exists())
                file.mkdirs();
        }
    }

    public static void main(String[] args) {
        long c = System.currentTimeMillis();
        System.out.println("------------------------------- Programming is running ------------------------------");
        System.out.println("|                                                                                   |");
        System.out.println("|                                                                                   |");
        loadDocs("files/IRW1.txt");
        calculateTF();
        invertIndexing();
        calculateIDF();
        calculateTFIDF();

        System.out.println("|                                                                                   |");
        System.out.println("|                                                                                   |");
        System.out.println("----------------------------- end, time spent: " + (System.currentTimeMillis() - c)
                + "ms -----------------------------");
    }
}
