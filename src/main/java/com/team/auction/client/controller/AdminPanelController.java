package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;

/**
 * Mục tiêu: Điều khiển Bảng điều khiển Quản trị viên (admin_panel.fxml).
 * Lý do: Hỗ trợ Admin quản lý người dùng (tìm kiếm, khóa/mở khóa) và quản lý phiên đấu giá (đóng cưỡng bức).
 * Triển khai: Gọi LIST_USERS, BAN_USER, UNBAN_USER, LIST_AUCTIONS và ADMIN_CLOSE_AUCTION bất đồng bộ qua ClientModel.
 */
public class AdminPanelController {

  protected static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML protected Label adminUserLabel;
  @FXML protected Button themeToggleButton;

  @FXML protected TextField userSearchField;
  @FXML protected Button refreshUsersButton;
  @FXML protected TableView<Map<String, Object>> usersTable;
  @FXML protected TableColumn<Map<String, Object>, String> colUsername;
  @FXML protected TableColumn<Map<String, Object>, String> colEmail;
  @FXML protected TableColumn<Map<String, Object>, String> colFullName;
  @FXML protected TableColumn<Map<String, Object>, String> colRole;
  @FXML protected TableColumn<Map<String, Object>, String> colUserStatus;
  @FXML protected TableColumn<Map<String, Object>, String> colBalance;
  @FXML protected TableColumn<Map<String, Object>, String> colRevenue;
  @FXML protected TableColumn<Map<String, Object>, Void> colUserAction;
  @FXML protected Label userStatusLabel;

  @FXML protected TextField auctionSearchField;
  @FXML protected Button refreshAuctionsButton;
  @FXML protected TableView<Map<String, Object>> auctionsTable;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionId;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionItemName;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionPrice;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionBids;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionStatus;
  @FXML protected TableColumn<Map<String, Object>, Void> colAuctionAction;
  @FXML protected Label auctionStatusLabel;

  protected List<Map<String, Object>> allUsers = new ArrayList<>();
  protected List<Map<String, Object>> allAuctions = new ArrayList<>();

  /**
   * Mục tiêu: Khởi tạo các bảng quản trị, thanh tìm kiếm và nạp dữ liệu từ Server.
   * Lý do: Chuẩn bị sẵn bảng người dùng/phiên và lắng nghe bộ lọc tìm kiếm tức thì.
   * Triển khai: Cấu hình bảng người dùng, gắn listener cho ô tìm kiếm và gọi handleRefreshUsers().
   */
  @FXML
  public void initialize() {
    ClientModel model = ClientModel.getInstance();
    if (adminUserLabel != null && model.getUsername() != null) {
      adminUserLabel.setText(model.getUsername() + " (ADMIN)");
    }
    ThemeManager.updateToggleButton(themeToggleButton);
    configureUsersTable();
    configureAuctionsTable();
    if (userSearchField != null) {
      userSearchField.textProperty().addListener((obs, oldVal, newVal) -> renderFilteredUsers());
    }
    if (auctionSearchField != null) {
      auctionSearchField.textProperty().addListener((obs, oldVal, newVal) -> renderFilteredAuctions());
    }
    handleRefreshUsers();
    handleRefreshAuctions();
  }

  /**
   * Mục tiêu: Cấu hình 8 cột của bảng Quản lý người dùng kèm nút Khóa / Mở khóa.
   * Lý do: Cho phép Admin nhìn toàn bộ thông tin tài khoản và khóa/mở khóa chỉ với 1 lần nhấn.
   * Triển khai: Gắn cellValueFactory cho 7 cột dữ liệu và cellFactory tùy biến cho cột Hành động.
   */
  protected void configureUsersTable() {
    if (colUsername != null) {
      colUsername.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "username")));
    }
    if (colEmail != null) {
      colEmail.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "email")));
    }
    if (colFullName != null) {
      colFullName.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "fullName", "name")));
    }
    if (colRole != null) {
      colRole.setCellValueFactory(c -> new SimpleStringProperty(
          ProfileController.formatRoleDisplay(readString(c.getValue(), "role"))));
    }
    if (colUserStatus != null) {
      colUserStatus.setCellValueFactory(c -> new SimpleStringProperty(
          ProfileController.formatStatusDisplay(readString(c.getValue(), "status"))));
    }
    if (colBalance != null) {
      colBalance.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "balance"))));
    }
    if (colRevenue != null) {
      colRevenue.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "revenue"))));
    }
    if (colUserAction != null) {
      colUserAction.setCellFactory(col -> new TableCell<>() {
        private final Button actionBtn = new Button("Khóa");

        {
          actionBtn.getStyleClass().add("btn-outline");
          actionBtn.setOnAction(e -> {
            Map<String, Object> row = getTableView().getItems().get(getIndex());
            String uid = readString(row, "userId", "id");
            boolean isBanned = "BANNED".equalsIgnoreCase(readString(row, "status"));
            toggleUserBanAsync(uid, !isBanned);
          });
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
          super.updateItem(item, empty);
          if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
            setGraphic(null);
            return;
          }
          Map<String, Object> row = getTableView().getItems().get(getIndex());
          boolean isBanned = "BANNED".equalsIgnoreCase(readString(row, "status"));
          boolean isAdminRow = "ADMIN".equalsIgnoreCase(readString(row, "role"));
          actionBtn.getStyleClass().removeAll("btn-outline", "btn-danger-outline");
          actionBtn.getStyleClass().add((!isBanned && !isAdminRow) ? "btn-danger-outline" : "btn-outline");
          actionBtn.setText(isBanned ? "Mở khóa" : "🔒 Khóa");
          actionBtn.setDisable(isAdminRow);
          actionBtn.setTooltip(isAdminRow ? new Tooltip("Không thể khóa tài khoản quản trị") : null);
          setGraphic(actionBtn);
        }
      });
    }
  }

  /**
   * Mục tiêu: Tải danh sách toàn bộ người dùng (LIST_USERS) bất đồng bộ từ Server.
   * Lý do: Giúp Admin cập nhật dữ liệu mới nhất mà không chặn JavaFX Application Thread.
   * Triển khai: Gửi LIST_USERS qua ClientModel.sendAndWait(), lưu vào allUsers và gọi renderFilteredUsers().
   */
  @FXML
  public void handleRefreshUsers() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setStatus(userStatusLabel, "Chưa kết nối tới máy chủ để tải danh sách người dùng.");
      return;
    }
    setButtonDisabled(refreshUsersButton, true);
    setStatus(userStatusLabel, "Đang tải danh sách người dùng...");

    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.LIST_USERS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          allUsers = parseMapList(res.getData(), "users");
          renderFilteredUsers();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể tải danh sách người dùng.";
          setStatus(userStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setButtonDisabled(refreshUsersButton, false);
      }
    }, "client-admin-list-users");
    worker.setDaemon(true);
    worker.start();
  }

  /** Lọc danh sách người dùng theo ô tìm kiếm và đổ vào usersTable trên JavaFX Application Thread. */
  protected void renderFilteredUsers() {
    String query = userSearchField != null ? userSearchField.getText() : "";
    List<Map<String, Object>> filtered = allUsers.stream()
        .filter(u -> matchesUserSearch(u, query))
        .toList();
    Platform.runLater(() -> {
      if (usersTable != null) {
        usersTable.setItems(FXCollections.observableArrayList(filtered));
      }
      if (userStatusLabel != null) {
        userStatusLabel.setText("Đã tải " + filtered.size() + " người dùng.");
      }
    });
  }

  /**
   * Mục tiêu: Kiểm tra một bản ghi người dùng có khớp từ khóa tìm kiếm theo username hoặc email không.
   * Lý do: Tách hàm lọc thuần để tìm kiếm tức thì và dễ viết unit test.
   * Triển khai: So khớp không phân biệt hoa thường trên các khóa username, email và fullName.
   */
  public static boolean matchesUserSearch(Map<String, Object> user, String query) {
    if (query == null || query.isBlank()) {
      return true;
    }
    if (user == null) {
      return false;
    }
    String q = query.trim().toLowerCase(Locale.ROOT);
    for (String key : List.of("username", "email", "fullName", "name")) {
      Object val = user.get(key);
      if (val != null && val.toString().toLowerCase(Locale.ROOT).contains(q)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Mục tiêu: Gửi yêu cầu BAN_USER hoặc UNBAN_USER bất đồng bộ để khóa/mở khóa tài khoản người dùng.
   * Lý do: Thực thi quyền kiểm soát người dùng của Admin và làm mới bảng ngay khi thành công.
   * Triển khai: Gửi payload chứa userId trên luồng nền và gọi lại handleRefreshUsers().
   */
  protected void toggleUserBanAsync(String userId, boolean ban) {
    ClientModel model = ClientModel.getInstance();
    if (userId == null || userId.isBlank() || !model.isConnected()) {
      return;
    }
    String action = ban ? ActionType.BAN_USER.name() : ActionType.UNBAN_USER.name();
    setStatus(userStatusLabel, ban ? "Đang khóa tài khoản..." : "Đang mở khóa tài khoản...");

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", userId);

        Response res = model.sendAndWait(action, payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          handleRefreshUsers();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Thao tác cập nhật trạng thái tài khoản thất bại.";
          setStatus(userStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-admin-ban-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Cấu hình 6 cột cho bảng Quản lý phiên đấu giá kèm nút Đóng phiên cưỡng bức.
   * Lý do: Cho phép Admin theo dõi mọi phiên trên sàn và đóng cưỡng bức phiên đang mở khi cần.
   * Triển khai: Gắn cellValueFactory cho 5 cột dữ liệu và TableCell tùy biến tạo nút "Đóng phiên".
   */
  protected void configureAuctionsTable() {
    if (colAuctionId != null) {
      colAuctionId.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "auctionId", "id")));
    }
    if (colAuctionItemName != null) {
      colAuctionItemName.setCellValueFactory(
          c -> new SimpleStringProperty(readString(c.getValue(), "itemName", "name", "title")));
    }
    if (colAuctionPrice != null) {
      colAuctionPrice.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "currentPrice", "startingPrice"))));
    }
    if (colAuctionBids != null) {
      colAuctionBids.setCellValueFactory(c -> new SimpleStringProperty(
          readString(c.getValue(), "bidCount", "totalBids").isBlank()
              ? "0"
              : readString(c.getValue(), "bidCount", "totalBids")));
    }
    if (colAuctionStatus != null) {
      colAuctionStatus.setCellValueFactory(c -> new SimpleStringProperty(
          AuctionCardFactory.formatStatusDisplay(readString(c.getValue(), "status"))));
    }
    if (colAuctionAction != null) {
      colAuctionAction.setCellFactory(col -> new TableCell<>() {
        private final Button closeBtn = new Button("Đóng phiên");

        {
          closeBtn.getStyleClass().add("btn-outline");
          closeBtn.setOnAction(e -> {
            Map<String, Object> row = getTableView().getItems().get(getIndex());
            String aucId = readString(row, "auctionId", "id");
            if (!aucId.isBlank()) {
              adminCloseAuctionAsync(aucId);
            }
          });
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
          super.updateItem(item, empty);
          if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
            setGraphic(null);
            return;
          }
          Map<String, Object> row = getTableView().getItems().get(getIndex());
          String st = readString(row, "status").toUpperCase(Locale.ROOT);
          boolean canClose = "PENDING".equals(st) || "RUNNING".equals(st);
          closeBtn.getStyleClass().removeAll("btn-outline", "btn-danger-outline");
          closeBtn.getStyleClass().add(canClose ? "btn-danger-outline" : "btn-outline");
          closeBtn.setText("🔒 Đóng phiên");
          closeBtn.setDisable(!canClose);
          setGraphic(closeBtn);
        }
      });
    }
  }

  /**
   * Mục tiêu: Tải danh sách toàn bộ phiên đấu giá (LIST_AUCTIONS) bất đồng bộ cho màn hình quản trị.
   * Lý do: Đồng bộ bảng quản trị phiên đấu giá mà không làm đơ giao diện JavaFX.
   * Triển khai: Gửi LIST_AUCTIONS qua ClientModel.sendAndWait(), lưu vào allAuctions và gọi renderFilteredAuctions().
   */
  @FXML
  public void handleRefreshAuctions() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setStatus(auctionStatusLabel, "Chưa kết nối tới máy chủ để tải danh sách phiên đấu giá.");
      return;
    }
    setButtonDisabled(refreshAuctionsButton, true);
    setStatus(auctionStatusLabel, "Đang tải danh sách phiên đấu giá...");

    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.LIST_AUCTIONS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          allAuctions = parseMapList(res.getData(), "auctions");
          renderFilteredAuctions();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể tải danh sách phiên đấu giá.";
          setStatus(auctionStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setButtonDisabled(refreshAuctionsButton, false);
      }
    }, "client-admin-list-auctions");
    worker.setDaemon(true);
    worker.start();
  }

  /** Lọc danh sách phiên đấu giá theo tên sản phẩm / ID và đổ vào auctionsTable. */
  protected void renderFilteredAuctions() {
    String query = auctionSearchField != null ? auctionSearchField.getText() : "";
    List<Map<String, Object>> filtered = allAuctions.stream()
        .filter(a -> AuctionListController.matchesSearchQuery(a, query))
        .toList();
    Platform.runLater(() -> {
      if (auctionsTable != null) {
        auctionsTable.setItems(FXCollections.observableArrayList(filtered));
      }
      if (auctionStatusLabel != null) {
        auctionStatusLabel.setText("Đã tải " + filtered.size() + " phiên đấu giá.");
      }
    });
  }

  /**
   * Mục tiêu: Gửi yêu cầu ADMIN_CLOSE_AUCTION bất đồng bộ để đóng cưỡng bức một phiên đấu giá.
   * Lý do: Thực thi quyền can thiệp khẩn cấp của quản trị viên và làm mới bảng ngay khi thành công.
   * Triển khai: Gửi payload chứa auctionId trên luồng nền qua ClientModel và gọi lại handleRefreshAuctions().
   */
  protected void adminCloseAuctionAsync(String auctionId) {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }
    setStatus(auctionStatusLabel, "Đang đóng cưỡng bức phiên " + auctionId + "...");

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(
            ActionType.ADMIN_CLOSE_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          handleRefreshAuctions();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể đóng phiên đấu giá.";
          setStatus(auctionStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-admin-close-auction");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Điều hướng quay lại màn hình danh sách phiên đấu giá.
   * Lý do: Cho phép Admin quay về xem sàn đấu giá bình thường.
   * Triển khai: Gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    ClientApp.switchScene("auction_list.fxml");
  }

  /**
   * Mục tiêu: Đăng xuất khỏi tài khoản Admin và xóa sạch phiên đăng nhập.
   * Lý do: Đảm bảo an toàn tài khoản quản trị khi rời khỏi màn hình Admin Panel.
   * Triển khai: Gửi LOGOUT bất đồng bộ, gọi ClientModel.clearSession() và chuyển về login.fxml.
   */
  @FXML
  public void handleLogout() {
    ClientModel model = ClientModel.getInstance();
    Thread worker = new Thread(() -> {
      try {
        if (model.isConnected()) {
          model.sendAndWait(ActionType.LOGOUT.name(), Collections.emptyMap(), 2000L);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        model.clearSession();
        ClientApp.switchScene("login.fxml");
      }
    }, "client-admin-logout");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển đổi phản hồi JSON sang danh sách Map chuẩn. */
  protected List<Map<String, Object>> parseMapList(Object rawData, String wrapperKey) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get(wrapperKey) instanceof List<?>) {
      listObj = wrapper.get(wrapperKey);
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object entry : rawList) {
      if (entry instanceof Map<?, ?> map) {
        Map<String, Object> converted = new HashMap<>();
        map.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<String, Object> map, String... keys) {
    if (map == null) {
      return "";
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null && !val.toString().isBlank()) {
        return val.toString().trim();
      }
    }
    return "";
  }

  /** Đọc giá trị BigDecimal từ Map theo danh sách khóa ưu tiên. */
  protected static BigDecimal readBigDecimal(Map<String, Object> map, String... keys) {
    if (map == null) {
      return BigDecimal.ZERO;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null) {
        try {
          return new BigDecimal(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return BigDecimal.ZERO;
  }

  /** Chuyển đổi chế độ Sáng / Tối cho toàn bộ ứng dụng. */
  @FXML
  public void handleToggleTheme() {
    if (themeToggleButton != null) {
      ThemeManager.toggle(themeToggleButton.getScene(), themeToggleButton);
    }
  }

  /** Cập nhật nhãn trạng thái chân trang an toàn trên JavaFX Application Thread. */
  protected void setStatus(Label label, String text) {
    Platform.runLater(() -> {
      if (label != null) {
        label.setText(text != null ? text : "");
      }
    });
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  protected void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }
}
