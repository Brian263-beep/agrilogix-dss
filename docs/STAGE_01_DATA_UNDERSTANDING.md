# Stage 1: Understanding the Dataset

## Learning goal

Before teaching a computer to make predictions, we must understand the information
we are giving it. In this stage, Java reads the agricultural operations dataset and answers basic
questions about its size, coverage, quality, and model targets.

No machine-learning model is trained in this stage.

## The files used

- `outputs/gmb_dss_synthetic_dataset.csv`: the dataset being examined.
- `DatasetInspector.java`: reads and calculates facts about the CSV.
- `DatasetSummary.java`: holds the calculated facts.
- `DatasetReportPrinter.java`: displays the facts in a readable report.
- `App.java`: starts the inspection process.

## Practical steps in IntelliJ IDEA

1. Open the project folder in IntelliJ.
2. Wait until Maven finishes loading the dependencies.
3. In the Project panel, open `src/main/java/zw/ac/msu/gmbdss/App.java`.
4. Find the green triangle next to `public static void main`.
5. Click it and select **Run 'App.main()'**.
6. Read the report in the Run window at the bottom of IntelliJ.

## Practical steps in PowerShell

Open PowerShell in the project folder and run:

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.App
```

To check the program automatically, run:

```powershell
mvn test
```

The ordinary test command skips the slower ND4J hardware test. To repeat the full
Java ML environment check, run:

```powershell
mvn -Penvironment-check test
```

## What the program does

1. Finds the CSV file in the `outputs` folder.
2. Reads the column headings.
3. Reads one row at a time so the whole file is not unnecessarily copied into memory.
4. Counts rows, columns, depots, products, provinces, and dataset splits.
5. Checks every cell for missing information.
6. Calculates minimum, mean, and maximum values for the model targets.
7. Counts hotspot observations and totals demand by product.
8. Prints the results without changing the original dataset.

## Meaning of key terms

- **Row:** one monthly observation for one product at one depot.
- **Column:** one type of information, such as product, rainfall, or demand.
- **Feature:** information supplied to a model to help it make a prediction.
- **Target:** the answer that the model will learn to predict.
- **Mean:** the ordinary average.
- **Missing value:** a blank cell where information should exist.
- **Training set:** historical records used to teach the model.
- **Validation set:** later records used to improve model settings.
- **Test set:** the newest records used for the final fair evaluation.

## Your learning exercise

After running the program, answer these questions in your project notes:

1. How many rows and columns are in the dataset?
2. How many depots, products, and provinces are represented?
3. Are there any missing values?
4. Why is the training set larger than the validation and test sets?
5. What are the three target variables for this research project?
6. Why should 2025 test records not be mixed into the training records?

## Expected conclusion

When the program runs successfully, we know Java can read the dataset and that the
data has the expected structure. The next practical stage will select useful
features and remove fields that could cause leakage or confuse the models.
