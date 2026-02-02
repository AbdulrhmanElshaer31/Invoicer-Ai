import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import controller.SessionManager;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        Parent root;

        if (SessionManager.getInstance().isLoggedIn()) {
            root = FXMLLoader.load(getClass().getResource("./pages/Main/Main.fxml"));
        } else {
            root = FXMLLoader.load(getClass().getResource("./pages/Login/Login.fxml"));
        }

        stage.setTitle("Invoicer - Invoice Management System");
        stage.setScene(new Scene(root));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
