import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;

//just a class to generate the dataset to work with

public class DataSetGenerator {

    public static void main(String[] args) throws IOException {
        //file creation
        String filePath = "data/mall_customers.csv";
        int rowCount = 200000; //هنا هنحدد عدد الrows اللي عايزنها في ال dataset

        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(filePath))) {
            //Header Row
            writer.write("CustomerID,Gender,Age,Annual Income (k$),Spending Score (1-100)");
            writer.newLine();

            Random rand = new Random();
            String[] genders = {"Male", "Female"};

            for (int i = 1; i <= rowCount; i++) {
                int id = i;
                String gender = genders[rand.nextInt(2)];
                int age = 18 + rand.nextInt(53);      // Random Age: 18-70
                int income = 15 + rand.nextInt(126);  // Random Income: 15k-140k
                int score = 1 + rand.nextInt(100);    // Random Score: 1-100

                // Write the row to the file
                writer.write(String.format("%d,%s,%d,%d,%d", id, gender, age, income, score));
                writer.newLine();
            }
        }

        System.out.println("Done! Created " + filePath + " with " + rowCount + " rows.");
    }
}
