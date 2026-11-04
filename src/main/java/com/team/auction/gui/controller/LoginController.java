package com.team.auction.gui.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/** Controller cho màn hình đăng nhập. */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  /** Xử lý thao tác đăng nhập khi người dùng nhấn nút. */
  @FXML
  public void handleLogin() {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng điền đủ thông tin!", true);
    } else {

      try {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auction_list.fxml"));
        Parent root = loader.load();

        // Lấy Stage (cửa sổ chính) hiện tại từ ô nhập liệu
        Stage stage = (Stage) usernameField.getScene().getWindow();

        // Gắn Scene mới và cập nhật tiêu đề, kích thước
        stage.setScene(new Scene(root, 1050, 680));
        stage.setTitle("VNA Online Auction - Sàn đấu giá trực tuyến");
        stage.setResizable(true);
        stage.centerOnScreen();

      } catch (Exception e) {
        setMessage("Lỗi chuyển màn hình: " + e.getMessage(), true);
      }
    }
  }
  private void setMessage(String msg, boolean isError) {
    if (isError) {
      messageLabel.setStyle("-fx-text-fill: red;");
    } else {
      messageLabel.setStyle("-fx-text-fill: green;");
    }
    messageLabel.setText(msg);
  }
}
