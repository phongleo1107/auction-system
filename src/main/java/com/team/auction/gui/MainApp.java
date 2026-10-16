package com.team.auction.gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/** Điểm khởi động JavaFX của ứng dụng client. */
public class MainApp extends Application {
  /** Hiển thị màn hình chào mừng tối thiểu của skeleton. */
  @Override
  public void start(Stage stage) {
    stage.setTitle("Auction System");
    stage.setScene(new Scene(new Label("Auction System - skeleton"), 640, 400));
    stage.show();
  }

  /** Khởi động ứng dụng JavaFX. */
  public static void main(String[] args) {
    launch(args);
  }
}
