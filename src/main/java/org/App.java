package org;

import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {

        MainView view =
                new MainView(stage);

        view.show();
    }

    public static void main(String[] args){
        launch(args);
    }
}