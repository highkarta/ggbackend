package ggbackend.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GPXParser {

    // Export waypoints {name, type, lat, lon} to a standard .gpx XML file
    public static String exportToGPX(String routeId, String routeTitle, List<String[]> waypoints, String outputDir) {
        File dir = new File(outputDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String filePath = outputDir + File.separator + routeId + ".gpx";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<gpx version=\"1.1\" creator=\"Gear &amp; Ghats\">\n");
            writer.write("  <metadata><name>" + routeTitle + "</name></metadata>\n");

            for (String[] wp : waypoints) {
                writer.write(String.format("  <wpt lat=\"%s\" lon=\"%s\">\n", wp[2], wp[3]));
                writer.write("    <name>" + wp[0] + "</name>\n");
                writer.write("    <type>" + wp[1] + "</type>\n");
                writer.write("  </wpt>\n");
            }

            writer.write("</gpx>\n");
            System.out.println("GPX exported successfully: " + filePath);
            return filePath;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    // Read waypoint names and coordinates back from a .gpx file
    public static List<String> parseWaypoints(String filePath) {
        List<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            String currentCoords = "";
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("<wpt ")) {
                    currentCoords = line.replace("<wpt ", "").replace(">", "");
                } else if (line.startsWith("<name>") && !currentCoords.isEmpty()) {
                    String name = line.replace("<name>", "").replace("</name>", "");
                    result.add(name + " (" + currentCoords + ")");
                    currentCoords = "";
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return result;
    }
}