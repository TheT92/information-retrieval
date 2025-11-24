package com.tian.assignment1;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tian.assignment1.util.Utils;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.util.StringUtils;

public class Task2 {
    private static ObjectMapper objectMapper = new ObjectMapper();

    // get original from json file, then add weight
    private static Map<String, Double> idf;
    private static List<Map<String, Double>> tfidf;
    private static Map<String, Set<Integer>> indices;
    private static List<String> titleList;

    // buffer all the queries at once
    private static List<String> originalQueries = new ArrayList<>();

    // step 1, load calculated data from files
    private static void loadData() {
        try {
            idf = objectMapper.readValue(
                    new File("output/idf.json"),
                    new TypeReference<HashMap<String, Double>>() {
                    });
            tfidf = objectMapper.readValue(
                    new File("output/tfidf.json"),
                    new TypeReference<ArrayList<Map<String, Double>>>() {
                    });
            indices = objectMapper.readValue(
                    new File("output/invertindexing.json"),
                    new TypeReference<HashMap<String, Set<Integer>>>() {
                    });
            titleList = objectMapper.readValue(
                    new File("output/titles.json"),
                    new TypeReference<ArrayList<String>>() {
                    });
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // step 2, load original queries from file
    public static void loadQueries(String path) {
        try (InputStream inputStream = Task2.class.getClassLoader().getResourceAsStream(path)) {
            if (inputStream == null)
                throw new IOException("File " + path + " not found");
            BufferedReader bfr = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            StringBuilder bufferedString = new StringBuilder();
            String s;
            // read each line of original file
            while ((s = bfr.readLine()) != null) {
                if (StringUtils.isNullOrEmpty(s))
                    continue;
                if (s.trim().isEmpty())
                    continue;
                // ignore "Document xxx", it's not valid content
                if (s.equals(Utils.DIVIDER)) {
                    // when meet "******...", means has finished reading a document
                    // cache content in List originalContents
                    originalQueries.add(bufferedString.toString());
                    bufferedString.setLength(0);
                } else {
                    bufferedString.append(s);
                    bufferedString.append(" ");
                }
            }
            if (bufferedString.length() > 0) {
                originalQueries.add(bufferedString.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // step 3, search by query
    public static void search(String query) {
        // do pre-processing to queries
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,lemma");
        StanfordCoreNLP stanfordCoreNLP = new StanfordCoreNLP(props);

        CoreDocument document = new CoreDocument(query);
        stanfordCoreNLP.annotate(document);
        Set<String> queries = new HashSet<>();
        Set<Integer> validDocs = new HashSet<>();
        boolean onlyContaionsStopWords = true;
        for (CoreLabel label : document.tokens()) {
            String word = label.lemma().toLowerCase();
            if (!Utils.STOP_WORDS.contains(word)) {
                onlyContaionsStopWords = false;
                if (word.endsWith(".") || word.endsWith(",")) {
                    word = word.substring(0, word.length() - 1);
                }
                if (indices.containsKey(label.word().toLowerCase())) {
                    word = label.word().toLowerCase();
                    queries.add(word);
                }
                queries.add(word);
                if (indices.containsKey(word)) {
                    validDocs.addAll(indices.get(word));
                }
            }
        }

        // when a query contains only stop words, print all docs and return
        if (onlyContaionsStopWords) {
            System.out.println("---> Find " + titleList.size() + " related docs.");
            System.out.println("---> (Only display the top 50 relevant documents)");
            System.out.println("---> All the keywords you searched lack a clear meaning, so all file names are returned in order. Please adjust your query terms to get more accurate query results.");
            System.out.println("");
            for (int i = 0; i < 50; i++) {
                System.out.println("---> [" + (i + 1) + "]");
                System.out.println("---> Doc " + (i + 1));
                System.out.println("---> Title: <" + titleList.get(i) + ">");
                System.out.println("---> Weight: NA");
                System.out.println("");
            }
            return;
        }

        // calculate queryIDF
        double idfSum = 0d;
        Map<String, Double> queryIdf = new HashMap<>();
        for (String key : idf.keySet()) {
            double num = idf.get(key);
            if (queries.contains(key)) {
                num *= 1.5;
            } else {
                num *= 0.5;
            }
            idfSum += Math.pow(num, 2);
            queryIdf.put(key, num);
        }
        idfSum = Math.sqrt(idfSum);

        // All the words in a valid document need to calculate Wi,j value
        Map<Integer, Double> docWeights = new HashMap<>();
        double wijWiqSum = 0d;
        double sqrtWij = 0d;
        for (Integer index : validDocs) {
            Map<String, Double> docTfIdf = tfidf.get(index - 1);
            for (String key : docTfIdf.keySet()) {
                double num = docTfIdf.get(key);
                wijWiqSum += num * queryIdf.getOrDefault(key, 0d);
                sqrtWij += Math.pow(num, 2);
            }
            sqrtWij = Math.sqrt(sqrtWij);
            docWeights.put(index, wijWiqSum / (sqrtWij * idfSum));
        }
        List<Integer> sortedList = docWeights.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        // print search result
        System.out.println("---> Find " + docWeights.size() + " related docs.");
        if (sortedList.size() > 50) {
            System.out.println("---> (Only display the top 50 relevant documents)");
        }
        System.out.println("");
        for (int i = 0; i < (sortedList.size() > 50 ? 50 : sortedList.size()); i++) {
            int docNumber = sortedList.get(i);
            System.out.println("---> [" + (i + 1) + "]");
            System.out.println("---> Doc" + docNumber);
            System.out.println("---> Title: <" + titleList.get(docNumber - 1) + ">");
            System.out.println("---> Weight: " + docWeights.get(docNumber));
            System.out.println("");
        }
    }

    public static void main(String[] args) {
        loadData();
        loadQueries("files/queries.txt");
        for (String query : originalQueries) {
            System.out.println(
                    "-------------------------------------------------------------- Search result begin --------------------------------------------------------------");
            System.out.println("");
            System.out.println("---> original query is: " + query);
            search(query);
            System.out.println("");
            System.out.println(
                    "--------------------------------------------------------------- Search result end ---------------------------------------------------------------");
            System.out.println("");
            System.out.println("");
            System.out.println("");
        }

    }
}
