# JavaFX Farm Dashboard

A desktop farm management and drone simulation dashboard built with JavaFX using the Composite and Singleton design patterns.

## Repository
- **GitLab Link:** [https://gitlab.com/Brandyn1234/farmdashboard](https://gitlab.com/Brandyn1234/farmdashboard)

## Prerequisites
- **Java JDK 17+** (or JDK 21+)
- **JavaFX SDK** (matching your JDK version)

## How to Run

### Option 1: Using Eclipse
1. Clone or download this repository and open **Eclipse**.
2. Go to **File > Import > General > Existing Projects into Workspace** (or create a new JavaFX Project and copy the `src` folder into it).
3. Right-click the project > **Build Path > Configure Build Path > Libraries**, and add the external `.jar` files from your JavaFX SDK `lib` folder.
4. Open `src/application/MainApp.java`, right-click, and select **Run As > Run Configurations...**
5. Under the **Arguments** tab, paste the following into **VM arguments** (update the path to match where your JavaFX SDK is saved):
   ```text
   --module-path "C:\path\to\javafx-sdk\lib" --add-modules javafx.controls,javafx.fxml
