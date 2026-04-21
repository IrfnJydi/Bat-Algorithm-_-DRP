package io;

import model.Node;
import model.NodeType;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DatasetReader {

    public static List<Node> readNodes(String filePath) {
        List<Node> nodes = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean readNodes = false;

            while ((line = br.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                if (line.equals("NODE_X_Y_TYPE")) {
                    readNodes = true;
                    continue;
                }

                if (!readNodes) {
                    continue;
                }

                String[] parts = line.split("\\s+");
                if (parts.length < 4) {
                    throw new IllegalArgumentException("Baris node tidak valid: " + line);
                }

                int id = Integer.parseInt(parts[0]);
                double x = Double.parseDouble(parts[1]);
                double y = Double.parseDouble(parts[2]);
                String rawType = parts[3].trim().toUpperCase();

                NodeType type;
                switch (rawType) {
                    case "DEPOT":
                        type = NodeType.DEPOT;
                        break;
                    case "CUSTOMER":
                        type = NodeType.CUSTOMER;
                        break;
                    case "CHARGING_STATION":
                        type = NodeType.CHARGING_STATION;
                        break;
                    default:
                        throw new IllegalArgumentException("Type node tidak dikenal: " + rawType);
                }

                nodes.add(new Node(id, x, y, type));
            }
        } catch (IOException e) {
            throw new RuntimeException("Gagal membaca dataset: " + filePath, e);
        }

        return nodes;
    }

    public static double[][] buildDistanceMatrix(List<Node> nodes) {
        int n = nodes.size();
        double[][] matrix = new double[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = i; j < n; j++) {
                if (i == j) {
                    matrix[i][j] = 0.0;
                } else {
                    double d = nodes.get(i).distanceTo(nodes.get(j));
                    matrix[i][j] = d;
                    matrix[j][i] = d;
                }
            }
        }

        return matrix;
    }
}