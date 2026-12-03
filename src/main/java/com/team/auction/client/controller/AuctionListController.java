package com.team.auction.client.controller;

import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;

/**
 * Mục tiêu: Điều khiển màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Hiển thị lưới thẻ phiên đấu giá từ Server, lọc theo trạng thái/danh mục, tìm kiếm và điều hướng theo vai trò.
 * Triển khai: Quản lý bộ lọc Sidebar, kết xuất thẻ qua AuctionCardFactory và cập nhật UI bằng Platform.runLater.
 */
public class AuctionListController {

  private static final String STATUS_ALL = "ALL";

  @FXML private Label avatarInitialLabel;
  @FXML private Label userSummaryLabel;
  @FXML private Button adminButton;

  @FXML private Button btnStatusAll;
  @FXML private Button btnStatusPending;
  @FXML private Button btnStatusRunning;
  @FXML private Button btnStatusFinished;
  @FXML private Button btnStatusPaid;
  @FXML private Button btnStatusCanceled;

  @FXML private CheckBox cbElectronics;
  @FXML private CheckBox cbArt;
  @FXML private CheckBox cbVehicle;
  @FXML private CheckBox cbFashion;
  @FXML private CheckBox cbCollectible;
  @FXML private CheckBox cbOther;

  @FXML private TextField searchField;
  @FXML private Button refreshButton;
  @FXML private Button createAuctionButton;
  @FXML private FlowPane auctionCardGrid;
  @FXML private Label statusLabel;

  private String selectedStatus = STATUS_ALL;

  /**
   * Mục tiêu: Khởi tạo thông tin thanh đầu trang và hiển thị danh sách phiên khi nạp FXML.
   * Lý do: Đồng bộ thông tin người dùng hiện tại và kết xuất các phiên có sẵn trong bộ nhớ đệm.
   * Triển khai: Cập nhật TopBar và gọi applyFiltersAndRender().
   */
  @FXML
  public void initialize() {
    renderTopBarUser();
    applyFiltersAndRender();
  }

  /** Cập nhật thông tin tên đăng nhập, vai trò và số dư của người dùng trên TopBar. */
  protected void renderTopBarUser() {
    ClientModel model = ClientModel.getInstance();
    Platform.runLater(() -> {
      String uname = model.getUsername() != null ? model.getUsername() : "khách";
      String roleText = ProfileController.formatRoleDisplay(model.getRole());
      String balanceText = MoneyInputFormatter.formatCommaVnd(model.getBalance());
      if (userSummaryLabel != null) {
        userSummaryLabel.setText(
            String.format("Xin chào, %s (%s) | Số dư: %s", uname, roleText, balanceText));
      }
      if (avatarInitialLabel != null && !uname.isBlank()) {
        avatarInitialLabel.setText(uname.substring(0, 1).toUpperCase(Locale.ROOT));
      }
    });
  }

  /** Lọc hiển thị tất cả các phiên đấu giá. */
  @FXML
  public void filterStatusAll() {
    selectStatus(STATUS_ALL, btnStatusAll);
  }

  /** Lọc hiển thị các phiên đấu giá sắp diễn ra (PENDING). */
  @FXML
  public void filterStatusPending() {
    selectStatus("PENDING", btnStatusPending);
  }

  /** Lọc hiển thị các phiên đấu giá đang diễn ra (RUNNING). */
  @FXML
  public void filterStatusRunning() {
    selectStatus("RUNNING", btnStatusRunning);
  }

  /** Lọc hiển thị các phiên đấu giá đã kết thúc (FINISHED). */
  @FXML
  public void filterStatusFinished() {
    selectStatus("FINISHED", btnStatusFinished);
  }

  /** Lọc hiển thị các phiên đấu giá đã thanh toán (PAID). */
  @FXML
  public void filterStatusPaid() {
    selectStatus("PAID", btnStatusPaid);
  }

  /** Lọc hiển thị các phiên đấu giá đã huỷ (CANCELED). */
  @FXML
  public void filterStatusCanceled() {
    selectStatus("CANCELED", btnStatusCanceled);
  }

  /** Cập nhật trạng thái bộ lọc hiện tại, tô sáng nút đang chọn và kết xuất lại lưới thẻ. */
  private void selectStatus(String status, Button activeButton) {
    this.selectedStatus = status;
    updateActiveStatusButton(activeButton);
    applyFiltersAndRender();
  }

  /** Đổi styleClass giữa sidebar-btn và sidebar-btn-active cho nhóm nút trạng thái. */
  private void updateActiveStatusButton(Button activeButton) {
    List<Button> buttons = Arrays.asList(
        btnStatusAll,
        btnStatusPending,
        btnStatusRunning,
        btnStatusFinished,
        btnStatusPaid,
        btnStatusCanceled);
    for (Button btn : buttons) {
      if (btn == null) {
        continue;
      }
      btn.getStyleClass().removeAll("sidebar-btn", "sidebar-btn-active");
      btn.getStyleClass().add(btn == activeButton ? "sidebar-btn-active" : "sidebar-btn");
    }
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có khớp bộ lọc trạng thái hiện tại hay không.
   * Lý do: Tách hàm lọc thuần để tái sử dụng và viết unit test không cần JavaFX Toolkit.
   * Triển khai: So sánh không phân biệt hoa thường và hỗ trợ cả hai cách viết CANCELED/CANCELLED.
   */
  public static boolean matchesStatusFilter(Map<String, Object> auction, String selectedStatus) {
    if (selectedStatus == null || STATUS_ALL.equalsIgnoreCase(selectedStatus)) {
      return true;
    }
    if (auction == null || auction.get("status") == null) {
      return false;
    }
    String actual = auction.get("status").toString().trim().toUpperCase(Locale.ROOT);
    String target = selectedStatus.trim().toUpperCase(Locale.ROOT);
    if ("CANCELED".equals(target)) {
      return "CANCELED".equals(actual) || "CANCELLED".equals(actual);
    }
    return target.equals(actual);
  }

  /**
   * Mục tiêu: Gom tập hợp các mã danh mục sản phẩm đang được người dùng tích chọn.
   * Lý do: Hỗ trợ lọc đa chọn trên 6 checkbox loại sản phẩm ở Sidebar.
   * Triển khai: Kiểm tra từng CheckBox; nếu không tích ô nào thì trả về tập rỗng (nghĩa là hiện tất cả).
   */
  private Set<String> collectSelectedCategories() {
    Set<String> categories = new HashSet<>();
    if (cbElectronics != null && cbElectronics.isSelected()) {
      categories.add("ELECTRONICS");
    }
    if (cbArt != null && cbArt.isSelected()) {
      categories.add("ART");
    }
    if (cbVehicle != null && cbVehicle.isSelected()) {
      categories.add("VEHICLE");
    }
    if (cbFashion != null && cbFashion.isSelected()) {
      categories.add("FASHION");
    }
    if (cbCollectible != null && cbCollectible.isSelected()) {
      categories.add("COLLECTIBLE");
    }
    if (cbOther != null && cbOther.isSelected()) {
      categories.add("OTHER");
    }
    return categories;
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có thuộc tập danh mục đang lọc hay không.
   * Lý do: Tách hàm lọc thuần để kết hợp cùng bộ lọc trạng thái và dễ viết unit test.
   * Triển khai: Nếu tập selectedCategories rỗng thì khớp tất cả; ngược lại so khớp mã category/itemCategory.
   */
  public static boolean matchesCategoryFilter(
      Map<String, Object> auction, Set<String> selectedCategories) {
    if (selectedCategories == null || selectedCategories.isEmpty()) {
      return true;
    }
    if (auction == null) {
      return false;
    }
    Object raw = auction.get("category") != null ? auction.get("category") : auction.get("itemCategory");
    String actual = raw != null ? raw.toString().trim().toUpperCase(Locale.ROOT) : "OTHER";
    return selectedCategories.contains(actual);
  }

  /**
   * Mục tiêu: Áp dụng các bộ lọc hiện tại lên danh sách phiên trong ClientModel và kết xuất Card Grid.
   * Lý do: Phản hồi ngay lập tức khi người dùng đổi bộ lọc trạng thái hoặc danh mục trên Sidebar.
   * Triển khai: Lọc cachedAuctions theo trạng thái + danh mục và cập nhật auctionCardGrid trên JavaFX Application Thread.
   */
  protected void applyFiltersAndRender() {
    List<Map<String, Object>> allAuctions = ClientModel.getInstance().getCachedAuctions();
    Set<String> selectedCategories = collectSelectedCategories();
    List<Map<String, Object>> filtered = allAuctions.stream()
        .filter(a -> matchesStatusFilter(a, selectedStatus))
        .filter(a -> matchesCategoryFilter(a, selectedCategories))
        .toList();

    Platform.runLater(() -> {
      if (auctionCardGrid == null) {
        return;
      }
      auctionCardGrid.getChildren().clear();
      if (filtered.isEmpty()) {
        Label emptyLabel = new Label("Không có phiên đấu giá nào phù hợp bộ lọc hiện tại.");
        emptyLabel.getStyleClass().add("text-muted");
        auctionCardGrid.getChildren().add(emptyLabel);
      } else {
        for (Map<String, Object> auction : filtered) {
          auctionCardGrid.getChildren().add(AuctionCardFactory.createCard(auction, this::openAuctionDetail));
        }
      }
      if (statusLabel != null) {
        statusLabel.setText("Hiển thị " + filtered.size() + " / " + allAuctions.size() + " phiên đấu giá.");
      }
    });
  }

  /** Mở phòng đấu giá chi tiết cho mã phiên được chọn. */
  protected void openAuctionDetail(String auctionId) {
    ClientModel.getInstance().setSelectedAuctionId(auctionId);
  }

  /** Xử lý khi người dùng tích/bỏ tích các checkbox loại sản phẩm. */
  @FXML
  public void onCategoryFilterChanged() {
    applyFiltersAndRender();
  }

  /** Làm mới danh sách phiên đấu giá từ Server. */
  @FXML
  public void refreshAuctions() {
    applyFiltersAndRender();
  }

  /** Mở phòng đấu giá chi tiết cho phiên đang được chọn. */
  @FXML
  public void handlePlaceBid() {
    String selectedId = ClientModel.getInstance().getSelectedAuctionId();
    if (selectedId != null && !selectedId.isBlank()) {
      openAuctionDetail(selectedId);
    }
  }

  /** Chuyển sang bảng điều khiển quản trị viên (chỉ dành cho ADMIN). */
  @FXML
  public void goToAdmin() {
    // Sẽ hoàn thiện điều hướng ở bước kế tiếp
  }

  /** Chuyển sang màn hình thông tin tài khoản cá nhân. */
  @FXML
  public void goToProfile() {
    // Sẽ hoàn thiện điều hướng ở bước kế tiếp
  }

  /** Chuyển sang màn hình tạo phiên / Dashboard người bán. */
  @FXML
  public void goToSellerDashboard() {
    // Sẽ hoàn thiện điều hướng ở bước kế tiếp
  }

  /** Đăng xuất khỏi phiên hiện tại. */
  @FXML
  public void handleLogout() {
    // Sẽ hoàn thiện đăng xuất ở bước kế tiếp
  }
}
