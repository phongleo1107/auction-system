package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.ProductImageCodec;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Mục tiêu: Điều khiển màn hình Phòng đấu giá chi tiết (bidding.fxml).
 * Lý do: Hiển thị thông tin sản phẩm, giá, đếm ngược, đặt giá thủ công/Auto-Bid, biểu đồ LineChart và lịch sử bid.
 * Triển khai: Tải dữ liệu bất đồng bộ qua ClientModel và cập nhật mọi thành phần UI bằng Platform.runLater.
 */
public class BiddingController {

  protected static final String PUSH_BID_PLACED = "BID_PLACED";
  protected static final String PUSH_AUCTION_EXTENDED = "AUCTION_EXTENDED";
  protected static final String PUSH_AUCTION_CLOSED = "AUCTION_CLOSED";
  protected static final long RESPONSE_TIMEOUT_MS = 5000L;
  protected static final BigDecimal FORFEIT_PENALTY_RATE = new BigDecimal("0.40");
  protected static final long AUTO_PAY_WINDOW_SECONDS = 300L;
  protected static final DateTimeFormatter CHART_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

  @FXML protected Label headerItemNameLabel;
  @FXML protected Label statusBadgeLabel;
  @FXML protected Label countdownLabel;

  @FXML protected ImageView itemImageView;
  @FXML protected Label itemNameLabel;
  @FXML protected Label categoryLabel;
  @FXML protected Label descriptionLabel;
  @FXML protected Label sellerLabel;
  @FXML protected Label startingPriceLabel;
  @FXML protected Label currentPriceLabel;
  @FXML protected Label minIncrementLabel;
  @FXML protected Label bidCountLabel;
  @FXML protected Label leaderLabel;

  @FXML protected VBox winnerBannerBox;
  @FXML protected Label winnerPayAmountLabel;
  @FXML protected Label winnerPenaltyLabel;
  @FXML protected Label winnerCountdownLabel;
  @FXML protected Button payNowButton;
  @FXML protected Button forfeitButton;

  @FXML protected VBox manualBidCard;
  @FXML protected TextField bidAmountField;
  @FXML protected Button placeBidButton;
  @FXML protected Label bidMessageLabel;

  @FXML protected VBox autoBidCard;
  @FXML protected TextField autoBidMaxField;
  @FXML protected TextField autoBidStepField;
  @FXML protected Button setAutoBidButton;
  @FXML protected Button cancelAutoBidButton;
  @FXML protected Label autoBidMessageLabel;

  @FXML protected VBox sellerSettingsCard;
  @FXML protected TextField editItemNameField;
  @FXML protected TextArea editItemDescriptionArea;
  @FXML protected VBox editElectronicsAttrsBox;
  @FXML protected TextField editElecBrandField;
  @FXML protected TextField editElecModelField;
  @FXML protected TextField editElecWarrantyField;
  @FXML protected VBox editArtAttrsBox;
  @FXML protected TextField editArtArtistField;
  @FXML protected TextField editArtYearField;
  @FXML protected TextField editArtMediumField;
  @FXML protected VBox editVehicleAttrsBox;
  @FXML protected TextField editVehMakeField;
  @FXML protected TextField editVehModelField;
  @FXML protected TextField editVehYearField;
  @FXML protected TextField editVehMileageField;
  @FXML protected VBox editFashionAttrsBox;
  @FXML protected TextField editFashionBrandField;
  @FXML protected TextField editFashionSizeField;
  @FXML protected TextField editFashionMaterialField;
  @FXML protected VBox editCollectibleAttrsBox;
  @FXML protected TextField editColOriginField;
  @FXML protected TextField editColYearField;
  @FXML protected TextField editColRarityField;
  @FXML protected Button saveSellerSettingsButton;
  @FXML protected Button closeAuctionEarlyButton;
  @FXML protected Label sellerSettingsMessageLabel;

  @FXML protected AreaChart<String, Number> priceChart;
  @FXML protected CategoryAxis timeAxis;
  @FXML protected NumberAxis priceAxis;
  @FXML protected Button btnRangeAll;
  @FXML protected Button btnRange1h;
  @FXML protected Button btnRangeToday;
  @FXML protected Label chartHoverLabel;

  @FXML protected Label historyCountPill;
  @FXML protected TableView<Map<String, Object>> bidHistoryTable;
  @FXML protected TableColumn<Map<String, Object>, String> colBidUser;
  @FXML protected TableColumn<Map<String, Object>, String> colBidAmount;
  @FXML protected TableColumn<Map<String, Object>, String> colBidTime;
  @FXML protected TableColumn<Map<String, Object>, String> colBidStatus;

  protected String auctionId;
  protected String itemId;
  protected String itemCategory = "OTHER";
  protected String sellerId;
  protected String sellerUsername;
  protected boolean sellerEditFormPopulated;
  protected String currentStatus = "RUNNING";
  protected BigDecimal startingPrice = BigDecimal.ZERO;
  protected BigDecimal currentPrice = BigDecimal.ZERO;
  protected BigDecimal minIncrement = BigDecimal.ZERO;
  protected BigDecimal minNextBid = BigDecimal.ZERO;
  protected int bidCount;
  protected String currentWinner;
  protected LocalDateTime endTime;
  protected Timeline countdownTimeline;
  protected XYChart.Series<String, Number> priceSeries;
  protected LocalDateTime autoPayDeadline;
  protected boolean paymentSettled;
  protected String chartRangeFilter = "ALL";
  protected final List<Map<String, Object>> bidRecordsAscending = new ArrayList<>();
  protected final ObservableList<Map<String, Object>> bidHistoryItems = FXCollections.observableArrayList();
  private final ConcurrentLinkedQueue<Map<String, Object>> pendingPushRecords = new ConcurrentLinkedQueue<>();
  private final AtomicBoolean pushFlushScheduled = new AtomicBoolean(false);

  /**
   * Mục tiêu: Khởi tạo màn hình Phòng đấu giá, gắn bộ định dạng tiền, cấu hình bảng/biểu đồ và tải dữ liệu từ Server.
   * Lý do: Hiển thị ngay dữ liệu thật của phiên đang được chọn trên ClientModel.
   * Triển khai: Gắn MoneyInputFormatter, cấu hình AreaChart + TableView lịch sử, đăng ký PUSH và gọi GET_AUCTION + BID_HISTORY.
   */
  @FXML
  public void initialize() {
    MoneyInputFormatter.attach(bidAmountField);
    MoneyInputFormatter.attach(autoBidMaxField);
    MoneyInputFormatter.attach(autoBidStepField);
    if (editItemDescriptionArea != null) {
      int maxLen = SellerDashboardController.MAX_DESCRIPTION_LENGTH;
      editItemDescriptionArea.setTextFormatter(new TextFormatter<String>(change -> {
        String newText = change.getControlNewText();
        if (newText.length() <= maxLen) {
          return change;
        }
        int overflow = newText.length() - maxLen;
        String added = change.getText();
        if (added != null && added.length() > overflow) {
          change.setText(added.substring(0, added.length() - overflow));
          return change;
        }
        return null;
      }));
      editItemDescriptionArea.textProperty().addListener((obs, oldVal, newVal) -> {
        if (newVal != null && newVal.length() > maxLen) {
          editItemDescriptionArea.setText(newVal.substring(0, maxLen));
        }
      });
    }
    this.auctionId = ClientModel.getInstance().getSelectedAuctionId();
    initPriceChart();
    configureBidHistoryTable();
    registerRealtimePushHandlers();
    startCountdownTimer();
    loadAuctionDetailAsync();
    loadBidHistoryAsync();
  }

  /**
   * Mục tiêu: Đăng ký lắng nghe 3 sự kiện PUSH realtime (BID_PLACED, AUCTION_EXTENDED, AUCTION_CLOSED) từ Server.
   * Lý do: Cập nhật ngay lập tức giá mới, biểu đồ LineChart, đồng hồ Anti-Sniping và trạng thái đóng phiên.
   * Triển khai: Đăng ký Consumer<Response> trên ClientModel theo đúng tên action từ AuctionEventManager.
   */
  protected void registerRealtimePushHandlers() {
    ClientModel model = ClientModel.getInstance();
    model.registerPushHandler(PUSH_BID_PLACED, this::onBidPlacedPush);
    model.registerPushHandler(PUSH_AUCTION_EXTENDED, this::onAuctionExtendedPush);
    model.registerPushHandler(PUSH_AUCTION_CLOSED, this::onAuctionClosedPush);
  }

  /** Hủy đăng ký các hàm lắng nghe PUSH khi người dùng rời khỏi phòng đấu giá. */
  protected void unregisterRealtimePushHandlers() {
    ClientModel model = ClientModel.getInstance();
    model.unregisterPushHandler(PUSH_BID_PLACED);
    model.unregisterPushHandler(PUSH_AUCTION_EXTENDED);
    model.unregisterPushHandler(PUSH_AUCTION_CLOSED);
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy BID_PLACED từ Server theo cơ chế gom lô (batching) và nối điểm O(1).
   * Lý do: Tránh đơ/treo JavaFX Application Thread khi nhận hàng trăm sự kiện Auto-Bid liên tiếp.
   * Triển khai: Đưa bản ghi vào hàng đợi pendingPushRecords và chỉ lập lịch duy nhất 1 lệnh Platform.runLater để xả lô.
   */
  protected void onBidPlacedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }

    BigDecimal newPrice = readBigDecimal(data, "currentPrice", "amount");
    BigDecimal bidAmount = readBigDecimal(data, "amount", "currentPrice");
    String bidder = readString(data, "bidderName", "bidderUsername", "bidderId");
    int totalBids = readInt(data, "totalBids", "bidCount");
    String rawBidTime = readString(data, "bidTime", "timestamp");

    if (newPrice.compareTo(BigDecimal.ZERO) > 0) {
      this.currentPrice = newPrice;
      BigDecimal step = this.minIncrement != null ? this.minIncrement : BigDecimal.ZERO;
      this.minNextBid = this.currentPrice.add(step.compareTo(BigDecimal.ZERO) > 0 ? step : BigDecimal.ONE);
    }
    if (!bidder.isBlank()) {
      this.currentWinner = bidder;
    }
    this.bidCount = totalBids > 0 ? totalBids : this.bidCount + 1;

    BigDecimal effectiveAmount = bidAmount.compareTo(BigDecimal.ZERO) > 0 ? bidAmount : this.currentPrice;
    Map<String, Object> record = new HashMap<>();
    record.put("bidderName", bidder);
    record.put("amount", effectiveAmount);
    record.put("bidTime", rawBidTime.isBlank() ? LocalDateTime.now().toString() : rawBidTime);
    synchronized (bidRecordsAscending) {
      bidRecordsAscending.add(record);
    }
    pendingPushRecords.offer(record);

    if (pushFlushScheduled.compareAndSet(false, true)) {
      Platform.runLater(this::flushPendingPushBids);
    }
  }

  /** Xả toàn bộ lô sự kiện BID_PLACED đang chờ trên JavaFX Thread theo kiểu nối tăng dần O(1) không vẽ lại cả biểu đồ. */
  private void flushPendingPushBids() {
    pushFlushScheduled.set(false);
    if (bidMessageLabel != null) {
      bidMessageLabel.setText("");
    }
    if (currentPriceLabel != null) {
      currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(this.currentPrice));
    }
    if (bidCountLabel != null) {
      bidCountLabel.setText(String.valueOf(this.bidCount));
    }
    if (leaderLabel != null && !this.currentWinner.isBlank()) {
      leaderLabel.setText(this.currentWinner);
    }

    if (priceSeries == null) {
      initPriceChart();
    }

    Map<String, Object> rec;
    int appended = 0;
    while ((rec = pendingPushRecords.poll()) != null) {
      bidHistoryItems.add(0, rec);
      appended++;
      if (priceSeries != null && isBidInChartRange(rec, chartRangeFilter)) {
        String timeText = formatTimeLabel(readString(rec, "bidTime", "timestamp", "createdAt", "time"));
        String bidder = readString(rec, "bidderName", "bidderUsername", "username", "bidderId");
        BigDecimal amount = readBigDecimal(rec, "amount", "price");
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
          int nextIndex = priceSeries.getData().size() + 1;
          String uniqueLabel = buildUniqueChartLabel(timeText, nextIndex);
          XYChart.Data<String, Number> point = new XYChart.Data<>(uniqueLabel, amount.doubleValue());
          priceSeries.getData().add(point);
          installPointTooltip(point, amount, timeText, bidder);
        }
      }
    }
    if (appended > 0 && historyCountPill != null) {
      historyCountPill.setText(bidHistoryItems.size() + " lượt");
    }
    // Nếu có sự kiện mới đến trong lúc đang xả lô thì lên lịch xả tiếp
    if (!pendingPushRecords.isEmpty() && pushFlushScheduled.compareAndSet(false, true)) {
      Platform.runLater(this::flushPendingPushBids);
    }
  }

  /** Kiểm tra một bản ghi đặt giá có thuộc khung thời gian lọc hiện tại của biểu đồ hay không. */
  private boolean isBidInChartRange(Map<String, Object> bid, String range) {
    if (bid == null || range == null || "ALL".equalsIgnoreCase(range)) {
      return true;
    }
    String raw = readString(bid, "bidTime", "timestamp", "createdAt", "time");
    try {
      LocalDateTime dt = LocalDateTime.parse(raw);
      LocalDateTime now = LocalDateTime.now();
      if ("1H".equalsIgnoreCase(range)) {
        return !dt.isBefore(now.minusHours(1));
      }
      if ("TODAY".equalsIgnoreCase(range)) {
        return dt.toLocalDate().equals(now.toLocalDate());
      }
    } catch (Exception ignored) {
      return true;
    }
    return true;
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy AUCTION_EXTENDED khi phiên được gia hạn thời gian (Anti-Sniping).
   * Lý do: Đồng bộ lại mốc endTime trên đồng hồ đếm ngược ngay lập tức.
   * Triển khai: Parse newEndTime, cập nhật endTime, gọi updateStatusBadgeAndCountdown() và thông báo cho người dùng.
   */
  protected void onAuctionExtendedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }
    String newEndRaw = readString(data, "newEndTime", "endTime");
    if (!newEndRaw.isBlank()) {
      try {
        this.endTime = LocalDateTime.parse(newEndRaw);
        updateStatusBadgeAndCountdown();
        setLabelMessage(bidMessageLabel, "Phiên đấu giá vừa được gia hạn thêm thời gian!", false);
      } catch (Exception ignored) {
        // Bỏ qua nếu định dạng thời gian không hợp lệ
      }
    }
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy AUCTION_CLOSED khi phiên đấu giá kết thúc hoặc bị đóng.
   * Lý do: Khóa thao tác đặt giá, cập nhật trạng thái/người thắng và bật banner thắng phiên nếu khớp user hiện tại.
   * Triển khai: Cập nhật currentStatus, currentWinner, currentPrice rồi gọi updateStatusBadgeAndCountdown().
   */
  protected void onAuctionClosedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }
    String status = readString(data, "status");
    this.currentStatus = status.isBlank() ? "FINISHED" : status;

    String winner = readString(data, "winnerName", "winnerId");
    if (!winner.isBlank()) {
      this.currentWinner = winner;
    }
    BigDecimal finalPrice = readBigDecimal(data, "auctionPrice", "currentPrice");
    if (finalPrice.compareTo(BigDecimal.ZERO) > 0) {
      this.currentPrice = finalPrice;
    }

    Platform.runLater(() -> {
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(this.currentPrice));
      }
      if (leaderLabel != null && !this.currentWinner.isBlank()) {
        leaderLabel.setText(this.currentWinner);
      }
    });
    updateStatusBadgeAndCountdown();
  }

  /**
   * Mục tiêu: Khởi tạo chuỗi dữ liệu (Series) cho biểu đồ LineChart biến động giá theo thời gian.
   * Lý do: Chuẩn bị sẵn Series để thêm điểm giá mới realtime mà không phải vẽ lại toàn bộ trục.
   * Triển khai: Tạo XYChart.Series mới, tắt animation để mượt khi nhận push liên tục và gắn vào priceChart.
   */
  protected void initPriceChart() {
    priceSeries = new XYChart.Series<>();
    priceSeries.setName("Giá đấu (VNĐ)");
    if (priceAxis != null) {
      priceAxis.setForceZeroInRange(false);
      priceAxis.setTickLabelFormatter(new StringConverter<>() {
        @Override
        public String toString(Number object) {
          if (object == null) {
            return "";
          }
          double val = object.doubleValue();
          if (Math.abs(val) >= 1_000_000.0) {
            double millions = val / 1_000_000.0;
            if (Math.abs(millions - Math.rint(millions)) < 0.001) {
              return String.format("%,.0f tr", millions);
            }
            return String.format("%,.1f tr", millions);
          }
          return String.format("%,.0f", val);
        }

        @Override
        public Number fromString(String string) {
          return 0;
        }
      });
    }
    if (timeAxis != null) {
      timeAxis.setAnimated(false);
    }
    if (priceChart != null) {
      priceChart.setAnimated(false);
      priceChart.getData().clear();
      priceChart.getData().add(priceSeries);
    }
  }

  /** Cấu hình bảng Lịch sử đặt giá 4 cột (Người đặt, Số tiền, Thời gian, Trạng thái Dẫn đầu/Bị vượt). */
  protected void configureBidHistoryTable() {
    if (bidHistoryTable != null) {
      bidHistoryTable.setItems(bidHistoryItems);
    }
    if (colBidUser != null) {
      colBidUser.setCellValueFactory(c -> new SimpleStringProperty(
          readString(c.getValue(), "bidderName", "bidderUsername", "username", "bidderId")));
    }
    if (colBidAmount != null) {
      colBidAmount.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "amount", "price"))));
    }
    if (colBidTime != null) {
      colBidTime.setCellValueFactory(c -> new SimpleStringProperty(
          formatTimeLabel(readString(c.getValue(), "bidTime", "timestamp", "createdAt", "time"))));
    }
    if (colBidStatus != null) {
      colBidStatus.setCellValueFactory(c -> new SimpleStringProperty(""));
      colBidStatus.setCellFactory(col -> new TableCell<>() {
        @Override
        protected void updateItem(String item, boolean empty) {
          super.updateItem(item, empty);
          if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
            setGraphic(null);
            return;
          }
          boolean leading = (getIndex() == 0);
          Label pill = new Label(leading ? "Dẫn đầu" : "Bị vượt");
          pill.getStyleClass().add(leading ? "badge-leading" : "badge-outbid");
          setGraphic(pill);
        }
      });
    }
  }

  /** Chọn hiển thị toàn bộ điểm giá trên biểu đồ. */
  @FXML
  public void filterChartAll() {
    selectChartRange("ALL", btnRangeAll);
  }

  /** Chọn lọc các điểm giá trong vòng 1 giờ gần nhất trên biểu đồ. */
  @FXML
  public void filterChart1h() {
    selectChartRange("1H", btnRange1h);
  }

  /** Chọn lọc các điểm giá trong ngày hôm nay trên biểu đồ. */
  @FXML
  public void filterChartToday() {
    selectChartRange("TODAY", btnRangeToday);
  }

  /** Cập nhật bộ lọc khung thời gian biểu đồ và vẽ lại AreaChart. */
  private void selectChartRange(String range, Button activeBtn) {
    this.chartRangeFilter = range;
    Button[] buttons = {btnRangeAll, btnRange1h, btnRangeToday};
    for (Button btn : buttons) {
      if (btn != null) {
        btn.getStyleClass().removeAll("filter-pill", "filter-pill-active");
        btn.getStyleClass().add(btn == activeBtn ? "filter-pill-active" : "filter-pill");
      }
    }
    refreshChartAndHistoryViews();
  }

  /** Đồng bộ vẽ lại AreaChart (theo bộ lọc thời gian) và TableView lịch sử đặt giá (mới nhất ở trên). */
  protected void refreshChartAndHistoryViews() {
    List<Map<String, Object>> snapshot;
    synchronized (bidRecordsAscending) {
      snapshot = new ArrayList<>(bidRecordsAscending);
    }
    rebuildChartFromBids(filterBidsByChartRange(snapshot, chartRangeFilter));

    List<Map<String, Object>> newestFirst = new ArrayList<>(snapshot);
    Collections.reverse(newestFirst);
    Platform.runLater(() -> {
      if (historyCountPill != null) {
        historyCountPill.setText(newestFirst.size() + " lượt");
      }
      bidHistoryItems.setAll(newestFirst);
    });
  }

  /** Lọc danh sách lượt đặt giá theo khung thời gian ALL, 1H hoặc TODAY. */
  private List<Map<String, Object>> filterBidsByChartRange(
      List<Map<String, Object>> bids, String range) {
    if (bids == null || bids.isEmpty() || "ALL".equalsIgnoreCase(range)) {
      return bids;
    }
    LocalDateTime now = LocalDateTime.now();
    List<Map<String, Object>> filtered = new ArrayList<>();
    for (Map<String, Object> bid : bids) {
      String raw = readString(bid, "bidTime", "timestamp", "createdAt", "time");
      try {
        LocalDateTime dt = LocalDateTime.parse(raw);
        if ("1H".equalsIgnoreCase(range) && !dt.isBefore(now.minusHours(1))) {
          filtered.add(bid);
        } else if ("TODAY".equalsIgnoreCase(range) && dt.toLocalDate().equals(now.toLocalDate())) {
          filtered.add(bid);
        }
      } catch (Exception ignored) {
        filtered.add(bid);
      }
    }
    return filtered;
  }

  /**
   * Mục tiêu: Thêm một điểm (thời gian, giá) mới lên AreaChart an toàn trên JavaFX Application Thread.
   * Lý do: Cập nhật ngay lập tức đường biểu đồ mỗi khi có lượt đặt giá mới từ Server mà không bị chồng điểm cùng giây.
   * Triển khai: Tạo nhãn trục X duy nhất qua buildUniqueChartLabel() và thêm XYChart.Data vào priceSeries trong Platform.runLater().
   */
  protected void appendChartPoint(String timeLabel, BigDecimal price) {
    if (price == null) {
      return;
    }
    String baseTime = (timeLabel != null && !timeLabel.isBlank())
        ? timeLabel.trim()
        : LocalDateTime.now().format(CHART_TIME_FORMAT);
    Platform.runLater(() -> {
      if (priceSeries == null) {
        initPriceChart();
      }
      if (priceSeries != null) {
        int nextIndex = priceSeries.getData().size() + 1;
        String uniqueLabel = buildUniqueChartLabel(baseTime, nextIndex);
        XYChart.Data<String, Number> point = new XYChart.Data<>(uniqueLabel, price.doubleValue());
        priceSeries.getData().add(point);
        installPointTooltip(point, price, baseTime, currentWinner);
      }
    });
  }

  /**
   * Mục tiêu: Vẽ lại toàn bộ đường biến động giá trên AreaChart từ danh sách lịch sử bid.
   * Lý do: Đồng bộ biểu đồ theo đúng thứ tự thời gian tăng dần khi vừa mở phòng đấu giá hoặc nhận lịch sử mới.
   * Triển khai: Xóa các điểm cũ trên priceSeries rồi nạp lần lượt từng điểm với nhãn duy nhất và Tooltip chi tiết.
   */
  protected void rebuildChartFromBids(List<Map<String, Object>> bidsAscending) {
    Platform.runLater(() -> {
      if (priceSeries == null) {
        initPriceChart();
      }
      if (priceSeries == null) {
        return;
      }
      priceSeries.getData().clear();
      if (timeAxis != null) {
        timeAxis.getCategories().clear();
      }
      if (bidsAscending == null) {
        return;
      }
      int index = 0;
      for (Map<String, Object> bid : bidsAscending) {
        String timeText = formatTimeLabel(readString(bid, "bidTime", "timestamp", "createdAt", "time"));
        String bidder = readString(bid, "bidderName", "bidderUsername", "username", "bidderId");
        BigDecimal amount = readBigDecimal(bid, "amount", "price");
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
          index++;
          String uniqueLabel = buildUniqueChartLabel(timeText, index);
          XYChart.Data<String, Number> point = new XYChart.Data<>(uniqueLabel, amount.doubleValue());
          priceSeries.getData().add(point);
          installPointTooltip(point, amount, timeText, bidder);
        }
      }
    });
  }

  /** Gắn sự kiện hover nội tuyến để hiển thị người dẫn đầu, giá và mốc giờ ngay trong thẻ biểu đồ (không mở popup). */
  private void installPointTooltip(
      XYChart.Data<String, Number> point, BigDecimal amount, String timeText, String bidder) {
    if (point == null) {
      return;
    }
    String userText = (bidder != null && !bidder.isBlank()) ? bidder : "Chưa có";
    String safeTime = (timeText != null && !timeText.isBlank()) ? timeText : "--:--:--";
    String hoverText = "Người dẫn đầu: " + userText
        + "  ·  Giá: " + MoneyInputFormatter.formatCommaVnd(amount)
        + "  ·  Thời gian: " + safeTime;

    if (point.getNode() != null) {
      attachChartHoverHandlers(point.getNode(), hoverText);
    } else {
      point.nodeProperty().addListener((obs, oldNode, newNode) -> {
        if (newNode != null) {
          attachChartHoverHandlers(newNode, hoverText);
        }
      });
    }
  }

  private void attachChartHoverHandlers(javafx.scene.Node node, String hoverText) {
    node.setStyle("-fx-cursor: hand;");
    node.setOnMouseEntered(e -> {
      node.setScaleX(1.35);
      node.setScaleY(1.35);
      if (chartHoverLabel != null) {
        chartHoverLabel.setText(hoverText);
        chartHoverLabel.setStyle("-fx-text-fill: #1d4ed8; -fx-font-weight: bold;");
      }
    });
    node.setOnMouseExited(e -> {
      node.setScaleX(1.0);
      node.setScaleY(1.0);
      if (chartHoverLabel != null) {
        chartHoverLabel.setText("Di chuột lên điểm trên biểu đồ để xem người dẫn đầu tại thời điểm đó");
        chartHoverLabel.setStyle("");
      }
    });
  }

  /**
   * Mục tiêu: Tạo nhãn trục X duy nhất cho mỗi lượt đặt giá trên CategoryAxis của LineChart.
   * Lý do: Tránh lỗi nhiều lượt bid (đặc biệt Auto-Bid) diễn ra trong cùng 1 giây bị JavaFX xếp chồng thành cột dọc.
   * Triển khai: Ghép số thứ tự lượt bid (#index) với mốc thời gian HH:mm:ss trên 2 dòng gọn gàng.
   */
  public static String buildUniqueChartLabel(String timeLabel, int bidIndex) {
    String safeTime = (timeLabel != null && !timeLabel.isBlank()) ? timeLabel.trim() : "--:--:--";
    int safeIndex = Math.max(1, bidIndex);
    return "#" + safeIndex + "\n" + safeTime;
  }

  /**
   * Mục tiêu: Trích xuất nhãn giờ:phút:giây (HH:mm:ss) từ chuỗi thời gian ISO-8601 hoặc văn bản.
   * Lý do: Hiển thị trục X gọn đẹp đúng như mockup biểu đồ giá và lịch sử bid.
   * Triển khai: Parse LocalDateTime nếu hợp lệ; nếu không, giữ chuỗi gốc hoặc lấy giờ hiện tại.
   */
  public static String formatTimeLabel(String rawTimestamp) {
    if (rawTimestamp == null || rawTimestamp.isBlank()) {
      return LocalDateTime.now().format(CHART_TIME_FORMAT);
    }
    try {
      return LocalDateTime.parse(rawTimestamp.trim()).format(CHART_TIME_FORMAT);
    } catch (Exception ignored) {
      return rawTimestamp.trim();
    }
  }

  /**
   * Mục tiêu: Tải danh sách lịch sử đặt giá (BID_HISTORY) từ Server trên luồng nền.
   * Lý do: Hiển thị đầy đủ các lượt đặt giá trước đó và vẽ lại đường biểu đồ giá khi vào phòng.
   * Triển khai: Gửi BID_HISTORY qua ClientModel.sendAndWait(), parse danh sách và gọi renderBidHistory().
   */
  protected void loadBidHistoryAsync() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.BID_HISTORY.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> bids = parseBidList(res.getData());
          renderBidHistory(bids);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-bid-history-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Đổ danh sách lịch sử đặt giá lên ListView (mới nhất ở trên) và đồng bộ LineChart.
   * Lý do: Người dùng dễ theo dõi lượt đặt giá mới nhất ở đầu danh sách và xu hướng tăng giá trên biểu đồ.
   * Triển khai: Format từng dòng theo mẫu "HH:mm:ss | username | giá VNĐ", đảo ngược cho ListView và giữ tăng dần cho biểu đồ.
   */
  protected void renderBidHistory(List<Map<String, Object>> bidsAscending) {
    synchronized (bidRecordsAscending) {
      bidRecordsAscending.clear();
      if (bidsAscending != null) {
        bidRecordsAscending.addAll(bidsAscending);
      }
    }
    refreshChartAndHistoryViews();
  }

  /**
   * Mục tiêu: Chèn ngay một dòng lịch sử đặt giá mới vào danh sách khi có sự kiện đặt giá realtime.
   * Lý do: Cập nhật bảng lịch sử và biểu đồ tức thì mà không cần gọi lại BID_HISTORY toàn bộ.
   * Triển khai: Thêm bản ghi mới vào bidRecordsAscending và gọi refreshChartAndHistoryViews().
   */
  protected void prependBidHistoryEntry(String timeLabel, String bidder, BigDecimal amount) {
    Map<String, Object> record = new HashMap<>();
    record.put("bidTime", timeLabel);
    record.put("bidderName", bidder);
    record.put("amount", amount);
    synchronized (bidRecordsAscending) {
      bidRecordsAscending.add(record);
    }
    refreshChartAndHistoryViews();
  }

  /**
   * Mục tiêu: Định dạng một dòng lịch sử đặt giá theo chuẩn "HH:mm:ss | username | số_tiền VNĐ".
   * Lý do: Khớp đúng định dạng hiển thị trong thiết kế phòng đấu giá và dễ kiểm thử.
   * Triển khai: Dùng MoneyInputFormatter.formatCommaVnd() nối với thời gian và tên người đặt giá.
   */
  public static String formatBidHistoryEntry(String timeLabel, String bidder, BigDecimal amount) {
    String time = (timeLabel != null && !timeLabel.isBlank()) ? timeLabel.trim() : "--:--:--";
    String user = (bidder != null && !bidder.isBlank()) ? bidder.trim() : "ẩn danh";
    return time + " | " + user + " | " + MoneyInputFormatter.formatCommaVnd(amount);
  }

  /** Chuyển đổi dữ liệu phản hồi JSON từ BID_HISTORY sang danh sách Map chuẩn. */
  private List<Map<String, Object>> parseBidList(Object rawData) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get("bids") instanceof List<?>) {
      listObj = wrapper.get("bids");
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object item : rawList) {
      if (item instanceof Map<?, ?> rawMap) {
        Map<String, Object> converted = new HashMap<>();
        rawMap.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /**
   * Mục tiêu: Tải thông tin chi tiết phiên (GET_AUCTION) và đăng ký theo dõi (WATCH_AUCTION) trên luồng nền.
   * Lý do: Không chặn luồng giao diện JavaFX khi chờ dữ liệu JSON từ Server.
   * Triển khai: Gửi GET_AUCTION qua ClientModel.sendAndWait(), nạp dữ liệu vào state và renderAuctionDetails().
   */
  protected void loadAuctionDetailAsync() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        model.sendRequest(ActionType.WATCH_AUCTION.name(), payload);
        Response res = model.sendAndWait(ActionType.GET_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess() && res.getData() instanceof Map<?, ?> map) {
          applyAuctionMap(map);
          renderAuctionDetails(map);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-auction-detail-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Cập nhật các trường trạng thái phiên đấu giá từ Map dữ liệu JSON. */
  protected void applyAuctionMap(Map<?, ?> map) {
    this.sellerId = readString(map, "sellerId");
    this.sellerUsername = readString(map, "sellerUsername", "sellerName", "sellerId");
    String status = readString(map, "status");
    if (!status.isBlank()) {
      this.currentStatus = status;
    }
    this.startingPrice = readBigDecimal(map, "startingPrice");
    this.currentPrice = readBigDecimal(map, "currentPrice", "startingPrice");
    this.minIncrement = readBigDecimal(map, "minBidStep", "minBidIncrement", "minIncrement", "step");
    this.minNextBid = readBigDecimal(map, "minNextBid");
    this.bidCount = readInt(map, "bidCount", "totalBids");
    this.currentWinner = readString(map, "winnerName", "currentWinnerUsername", "currentWinnerName", "currentWinnerId");
    String endTimeRaw = readString(map, "endTime");
    if (!endTimeRaw.isBlank()) {
      try {
        this.endTime = LocalDateTime.parse(endTimeRaw);
      } catch (Exception ignored) {
        // Giữ nguyên endTime nếu chuỗi thời gian không phải ISO-8601
      }
    }
  }

  /**
   * Mục tiêu: Hiển thị chi tiết sản phẩm, người bán, giá khởi điểm, giá hiện tại, bước nhảy và người dẫn đầu.
   * Lý do: Cập nhật đồng bộ toàn bộ thông tin trên cột trái của phòng đấu giá.
   * Triển khai: Bọc toàn bộ thao tác đổi text và nạp ảnh trong Platform.runLater().
   */
  protected void renderAuctionDetails(Map<?, ?> map) {
    String loadedItemId = readString(map, "itemId");
    if (!loadedItemId.isBlank()) {
      this.itemId = loadedItemId;
    }
    String itemName = readString(map, "itemName", "name", "title");
    String category = readString(map, "category", "itemCategory");
    if (!category.isBlank()) {
      this.itemCategory = category.trim().toUpperCase(Locale.ROOT);
    }
    String descriptionRaw = readString(map, "itemDescription", "description");
    String cleanDesc = ProductImageCodec.stripImageMarker(descriptionRaw);
    Object rawAttrs = map.get("attributes");
    String attrsSummary = formatItemAttributesSummary(rawAttrs);
    String description = !attrsSummary.isBlank()
        ? (cleanDesc.isBlank() ? attrsSummary : cleanDesc + "\n" + attrsSummary)
        : cleanDesc;
    String imageUrl = readString(map, "imageUrl", "imagePath");

    Platform.runLater(() -> {
      if (headerItemNameLabel != null && !itemName.isBlank()) {
        headerItemNameLabel.setText(itemName);
      }
      if (itemNameLabel != null && !itemName.isBlank()) {
        itemNameLabel.setText(itemName);
      }
      if (categoryLabel != null) {
        categoryLabel.setText(AuctionCardFactory.formatCategoryDisplay(category));
      }
      if (descriptionLabel != null) {
        descriptionLabel.setText(description);
      }
      if (sellerLabel != null) {
        sellerLabel.setText("Người bán: " + (sellerUsername.isBlank() ? "-" : sellerUsername));
      }
      if (startingPriceLabel != null) {
        startingPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(startingPrice));
      }
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(currentPrice));
      }
      if (minIncrementLabel != null) {
        minIncrementLabel.setText(MoneyInputFormatter.formatCommaVnd(minIncrement));
      }
      if (bidCountLabel != null) {
        bidCountLabel.setText(String.valueOf(bidCount));
      }
      updateSellerSettingsPanel(itemName, cleanDesc, rawAttrs);
      if (leaderLabel != null) {
        leaderLabel.setText(currentWinner.isBlank() ? "Chưa có" : currentWinner);
      }
      String resolvedImage = AuctionCardFactory.resolveProductImageUrl(
          imageUrl, itemId, itemName, category, descriptionRaw);
      if (itemImageView != null && !resolvedImage.isBlank()) {
        try {
          Image img = ProductImageCodec.loadJavaFxImage(resolvedImage);
          if (img != null && !img.isError()) {
            itemImageView.setSmooth(true);
            itemImageView.setImage(img);
          }
        } catch (IllegalArgumentException ignored) {
          // Bỏ qua nếu URL ảnh không hợp lệ
        }
      }
      updateStatusBadgeAndCountdown();
    });
  }

  /**
   * Mục tiêu: Khởi chạy bộ đếm ngược mỗi 1 giây trên JavaFX Application Thread.
   * Lý do: Cập nhật thời gian còn lại theo thời gian thực và cảnh báo đỏ trong 30 giây cuối.
   * Triển khai: Dùng Timeline lặp vô hạn với KeyFrame 1 giây gọi updateStatusBadgeAndCountdown().
   */
  protected void startCountdownTimer() {
    stopCountdownTimer();
    countdownTimeline = new Timeline(
        new KeyFrame(javafx.util.Duration.seconds(1), e -> updateStatusBadgeAndCountdown()));
    countdownTimeline.setCycleCount(Timeline.INDEFINITE);
    countdownTimeline.play();
  }

  /** Dừng bộ đếm ngược khi rời khỏi màn hình Phòng đấu giá để tránh rò rỉ tài nguyên. */
  protected void stopCountdownTimer() {
    if (countdownTimeline != null) {
      countdownTimeline.stop();
      countdownTimeline = null;
    }
  }

  /**
   * Mục tiêu: Cập nhật badge trạng thái phiên và đồng hồ đếm ngược trên TopBar.
   * Lý do: Đồng bộ trực quan trạng thái phiên (đang diễn ra / đã kết thúc) và khóa nút đặt giá khi hết phiên.
   * Triển khai: Tính số giây còn lại so với endTime, đổi CSS badge và class countdown-label/countdown-urgent.
   */
  protected void updateStatusBadgeAndCountdown() {
    String statusUpper = currentStatus != null ? currentStatus.trim().toUpperCase(Locale.ROOT) : "RUNNING";
    boolean isEnded = "FINISHED".equals(statusUpper)
        || "PAID".equals(statusUpper)
        || "CANCELED".equals(statusUpper)
        || "CANCELLED".equals(statusUpper);

    long remainingSeconds = -1;
    if (endTime != null) {
      remainingSeconds = Duration.between(LocalDateTime.now(), endTime).getSeconds();
      if (remainingSeconds <= 0) {
        remainingSeconds = 0;
        if ("RUNNING".equals(statusUpper)) {
          isEnded = true;
          statusUpper = "FINISHED";
        }
      }
    }

    final boolean endedFinal = isEnded;
    final String finalStatus = statusUpper;
    final long finalRemaining = remainingSeconds;

    Platform.runLater(() -> {
      if (statusBadgeLabel != null) {
        statusBadgeLabel.getStyleClass().removeAll(
            "badge-running", "badge-pending", "badge-finished", "badge-paid", "badge-cancelled");
        statusBadgeLabel.getStyleClass().add(AuctionCardFactory.resolveStatusBadgeClass(finalStatus));
        statusBadgeLabel.setText(
            "Phiên đấu giá " + AuctionCardFactory.formatStatusDisplay(finalStatus).toLowerCase(Locale.ROOT));
      }

      if (countdownLabel != null) {
        countdownLabel.getStyleClass().removeAll("countdown-label", "countdown-urgent");
        if (endedFinal) {
          countdownLabel.getStyleClass().add("countdown-urgent");
          countdownLabel.setText("Phiên đã kết thúc");
        } else if (finalRemaining >= 0) {
          countdownLabel.getStyleClass().add(finalRemaining <= 30 ? "countdown-urgent" : "countdown-label");
          countdownLabel.setText(formatRemainingSeconds(finalRemaining));
        } else {
          countdownLabel.getStyleClass().add("countdown-label");
          countdownLabel.setText("--:--");
        }
      }

      if (placeBidButton != null) {
        placeBidButton.setDisable(endedFinal);
      }
      if (setAutoBidButton != null) {
        setAutoBidButton.setDisable(endedFinal);
      }
      if (saveSellerSettingsButton != null) {
        saveSellerSettingsButton.setDisable(endedFinal);
      }
      if (closeAuctionEarlyButton != null) {
        closeAuctionEarlyButton.setDisable(endedFinal);
      }
      updateWinnerBanner(finalStatus);
    });
  }

  /** Hiển thị thẻ cài đặt phiên đấu giá cho chủ phiên (Seller) và ẩn thẻ đặt giá / Auto-Bid. */
  protected void updateSellerSettingsPanel(String itemName, String cleanDesc, Object rawAttrs) {
    ClientModel model = ClientModel.getInstance();
    boolean isOwner = isSellerSelfBidding(
        model.getUserId(), model.getUsername(), sellerId, sellerUsername);

    setNodeVisible(manualBidCard, !isOwner);
    setNodeVisible(autoBidCard, !isOwner);
    setNodeVisible(sellerSettingsCard, isOwner);

    if (!isOwner) {
      return;
    }

    String cat = itemCategory != null ? itemCategory.trim().toUpperCase(Locale.ROOT) : "OTHER";
    setNodeVisible(editElectronicsAttrsBox, "ELECTRONICS".equals(cat));
    setNodeVisible(editArtAttrsBox, "ART".equals(cat));
    setNodeVisible(editVehicleAttrsBox, "VEHICLE".equals(cat));
    setNodeVisible(editFashionAttrsBox, "FASHION".equals(cat));
    setNodeVisible(editCollectibleAttrsBox, "COLLECTIBLE".equals(cat));

    if (!sellerEditFormPopulated) {
      sellerEditFormPopulated = true;
      if (editItemNameField != null) {
        editItemNameField.setText(itemName != null ? itemName : "");
      }
      if (editItemDescriptionArea != null) {
        editItemDescriptionArea.setText(cleanDesc != null ? cleanDesc : "");
      }
      if (rawAttrs instanceof Map<?, ?> attrs) {
        if ("ELECTRONICS".equals(cat)) {
          setFieldText(editElecBrandField, attrs.get("brand"));
          setFieldText(editElecModelField, attrs.get("model"));
          setFieldText(editElecWarrantyField, formatNumericAttr(attrs.get("warrantyMonths")));
        } else if ("ART".equals(cat)) {
          setFieldText(editArtArtistField, attrs.get("artist"));
          setFieldText(editArtYearField, formatNumericAttr(attrs.get("yearCreated")));
          setFieldText(editArtMediumField, attrs.get("medium"));
        } else if ("VEHICLE".equals(cat)) {
          setFieldText(editVehMakeField, attrs.get("make"));
          setFieldText(editVehModelField, attrs.get("model"));
          setFieldText(editVehYearField, formatNumericAttr(attrs.get("year")));
          setFieldText(editVehMileageField, formatNumericAttr(attrs.get("mileageKm")));
        } else if ("FASHION".equals(cat)) {
          setFieldText(editFashionBrandField, attrs.get("brand"));
          setFieldText(editFashionSizeField, attrs.get("size"));
          setFieldText(editFashionMaterialField, attrs.get("material"));
        } else if ("COLLECTIBLE".equals(cat)) {
          setFieldText(editColOriginField, attrs.get("origin"));
          setFieldText(editColYearField, formatNumericAttr(attrs.get("year")));
          setFieldText(editColRarityField, attrs.get("rarity"));
        }
      }
    }
  }

  /** Lưu thay đổi tên, mô tả và thuộc tính sản phẩm của phiên đấu giá hiện tại. */
  @FXML
  public void handleSaveSellerSettings() {
    String name = editItemNameField != null ? editItemNameField.getText().trim() : "";
    String description = editItemDescriptionArea != null ? editItemDescriptionArea.getText().trim() : "";
    if (name.isBlank()) {
      setLabelMessage(sellerSettingsMessageLabel, "Tên sản phẩm không được để trống!", true);
      return;
    }
    if (description.length() > SellerDashboardController.MAX_DESCRIPTION_LENGTH) {
      setLabelMessage(
          sellerSettingsMessageLabel,
          "Mô tả sản phẩm không được vượt quá "
              + SellerDashboardController.MAX_DESCRIPTION_LENGTH + " ký tự!",
          true);
      return;
    }

    Map<String, Object> attributes;
    try {
      attributes = collectSellerEditAttributes();
    } catch (IllegalArgumentException e) {
      setLabelMessage(sellerSettingsMessageLabel, e.getMessage(), true);
      return;
    }

    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(sellerSettingsMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(saveSellerSettingsButton, true);
    setLabelMessage(sellerSettingsMessageLabel, "Đang lưu thay đổi...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        if (itemId != null && !itemId.isBlank()) {
          payload.put("itemId", itemId);
        }
        if (auctionId != null && !auctionId.isBlank()) {
          payload.put("auctionId", auctionId);
        }
        payload.put("name", name);
        payload.put("description", description);
        payload.put("attributes", attributes);

        Response res = model.sendAndWait(ActionType.UPDATE_ITEM.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(sellerSettingsMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          sellerEditFormPopulated = false;
          setLabelMessage(sellerSettingsMessageLabel, "✓ Đã lưu thay đổi sản phẩm!", false);
          loadAuctionDetailAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              sellerSettingsMessageLabel,
              err != null && !err.isBlank() ? err : "Không thể cập nhật sản phẩm!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(sellerSettingsMessageLabel, "Thao tác cập nhật bị gián đoạn.", true);
      } finally {
        setButtonDisabled(saveSellerSettingsButton, false);
      }
    }, "client-update-item-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Kết thúc phiên đấu giá sớm ngay trong phòng đấu giá của người bán. */
  @FXML
  public void handleCloseAuctionEarly() {
    if (auctionId == null || auctionId.isBlank()) {
      return;
    }
    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
    confirm.setTitle("Xác nhận kết thúc phiên");
    confirm.setHeaderText("Kết thúc phiên đấu giá sớm?");
    confirm.setContentText(
        "Nếu đã có người đặt giá, phiên sẽ chuyển sang Đã kết thúc cho người dẫn đầu; nếu chưa có ai đặt, phiên sẽ bị Hủy.");
    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
      return;
    }

    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(sellerSettingsMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(closeAuctionEarlyButton, true);
    setLabelMessage(sellerSettingsMessageLabel, "Đang đóng phiên đấu giá...", false);

    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.CLOSE_MY_AUCTION.name(), Map.of("auctionId", auctionId), RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(sellerSettingsMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(sellerSettingsMessageLabel, "✓ Đã kết thúc phiên đấu giá!", false);
          loadAuctionDetailAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              sellerSettingsMessageLabel,
              err != null && !err.isBlank() ? err : "Không thể kết thúc phiên đấu giá!",
              true);
          setButtonDisabled(closeAuctionEarlyButton, false);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(sellerSettingsMessageLabel, "Thao tác đóng phiên bị gián đoạn.", true);
        setButtonDisabled(closeAuctionEarlyButton, false);
      }
    }, "client-close-early-worker");
    worker.setDaemon(true);
    worker.start();
  }

  private Map<String, Object> collectSellerEditAttributes() {
    String cat = itemCategory != null ? itemCategory.trim().toUpperCase(Locale.ROOT) : "OTHER";
    if ("ELECTRONICS".equals(cat)) {
      return SellerDashboardController.buildElectronicsAttributes(
          safeFieldText(editElecBrandField),
          safeFieldText(editElecModelField),
          safeFieldText(editElecWarrantyField));
    }
    if ("ART".equals(cat)) {
      return SellerDashboardController.buildArtAttributes(
          safeFieldText(editArtArtistField),
          safeFieldText(editArtYearField),
          safeFieldText(editArtMediumField));
    }
    if ("VEHICLE".equals(cat)) {
      return SellerDashboardController.buildVehicleAttributes(
          safeFieldText(editVehMakeField),
          safeFieldText(editVehModelField),
          safeFieldText(editVehYearField),
          safeFieldText(editVehMileageField));
    }
    if ("FASHION".equals(cat)) {
      return SellerDashboardController.buildFashionAttributes(
          safeFieldText(editFashionBrandField),
          safeFieldText(editFashionSizeField),
          safeFieldText(editFashionMaterialField));
    }
    if ("COLLECTIBLE".equals(cat)) {
      return SellerDashboardController.buildCollectibleAttributes(
          safeFieldText(editColOriginField),
          safeFieldText(editColYearField),
          safeFieldText(editColRarityField));
    }
    return Collections.emptyMap();
  }

  private static void setNodeVisible(javafx.scene.Node node, boolean visible) {
    if (node != null) {
      node.setVisible(visible);
      node.setManaged(visible);
    }
  }

  private static void setFieldText(TextField field, Object value) {
    if (field != null && value != null) {
      field.setText(value.toString().trim());
    }
  }

  private static String safeFieldText(TextField field) {
    return (field != null && field.getText() != null) ? field.getText().trim() : "";
  }

  private static String formatNumericAttr(Object value) {
    if (value == null) {
      return "";
    }
    if (value instanceof Number n) {
      return String.valueOf(n.intValue());
    }
    String raw = value.toString().trim();
    if (raw.endsWith(".0")) {
      return raw.substring(0, raw.length() - 2);
    }
    return raw;
  }

  /**
   * Mục tiêu: Hiển thị hoặc ẩn banner thắng phiên đấu giá kèm số tiền phải trả, phí phạt 40% và đếm ngược thanh toán.
   * Lý do: Đáp ứng đúng luồng hậu đấu giá khi người dùng hiện tại là người thắng phiên FINISHED.
   * Triển khai: Kiểm tra trạng thái FINISHED và người thắng trùng khớp user hiện tại, tính phí phạt và đếm ngược 5 phút.
   */
  protected void updateWinnerBanner(String statusUpper) {
    if (winnerBannerBox == null) {
      return;
    }
    ClientModel model = ClientModel.getInstance();
    boolean isCurrentUserWinner = isCurrentUserWinner(model.getUserId(), model.getUsername(), currentWinner);
    boolean showBanner = "FINISHED".equals(statusUpper) && isCurrentUserWinner && !paymentSettled;

    winnerBannerBox.setVisible(showBanner);
    winnerBannerBox.setManaged(showBanner);

    if (!showBanner) {
      return;
    }

    if (autoPayDeadline == null) {
      autoPayDeadline = LocalDateTime.now().plusSeconds(AUTO_PAY_WINDOW_SECONDS);
    }

    BigDecimal penalty = calculateForfeitPenalty(startingPrice);
    if (winnerPayAmountLabel != null) {
      winnerPayAmountLabel.setText("Số tiền phải trả: " + MoneyInputFormatter.formatCommaVnd(currentPrice));
    }
    if (winnerPenaltyLabel != null) {
      winnerPenaltyLabel.setText(
          "Nếu bỏ, bạn sẽ mất "
              + MoneyInputFormatter.formatCommaVnd(penalty)
              + " phí phạt (40% giá khởi điểm) cho người bán.");
    }

    long secondsLeft = Duration.between(LocalDateTime.now(), autoPayDeadline).getSeconds();
    if (secondsLeft <= 0) {
      if (winnerCountdownLabel != null) {
        winnerCountdownLabel.setText("⏱ Đang tự động thanh toán...");
      }
      handlePayWinner();
    } else if (winnerCountdownLabel != null) {
      winnerCountdownLabel.setText("⏱ Tự động thanh toán sau " + formatRemainingSeconds(secondsLeft));
    }
  }

  /**
   * Mục tiêu: Tính mức phí phạt bằng 40% giá khởi điểm nếu người thắng bỏ nhận hàng.
   * Lý do: Tách hàm tính thuần bằng BigDecimal để tránh sai số dấu phẩy động và dễ viết unit test.
   * Triển khai: Nhân startingPrice với 0.40 và làm tròn HALF_UP về đơn vị VNĐ nguyên.
   */
  public static BigDecimal calculateForfeitPenalty(BigDecimal startingPrice) {
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    return startingPrice.multiply(FORFEIT_PENALTY_RATE).setScale(0, RoundingMode.HALF_UP);
  }

  /** Kiểm tra người dùng hiện tại có trùng khớp với người thắng phiên đấu giá hay không. */
  public static boolean isCurrentUserWinner(String userId, String username, String winner) {
    if (winner == null || winner.isBlank()) {
      return false;
    }
    if (userId != null && !userId.isBlank() && userId.equals(winner)) {
      return true;
    }
    return username != null && !username.isBlank() && username.equalsIgnoreCase(winner);
  }

  /**
   * Mục tiêu: Định dạng số giây còn lại thành chuỗi mm:ss hoặc HH:mm:ss.
   * Lý do: Tách hàm thuần định dạng đồng hồ đếm ngược để dùng chung và dễ viết unit test.
   * Triển khai: Quy đổi giờ, phút, giây và pad 2 chữ số 0.
   */
  public static String formatRemainingSeconds(long totalSeconds) {
    if (totalSeconds <= 0) {
      return "00:00";
    }
    long hours = totalSeconds / 3600;
    long minutes = (totalSeconds % 3600) / 60;
    long seconds = totalSeconds % 60;
    if (hours > 0) {
      return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format("%02d:%02d", minutes, seconds);
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá đặt thủ công, chặn người bán tự đấu giá và gửi PLACE_BID bất đồng bộ.
   * Lý do: Ngăn đặt giá sai quy định ngay ở Client và không làm đơ giao diện khi gửi qua Socket.
   * Triển khai: Validate qua validateManualBid(...), khóa nút Đặt giá tạm thời và gọi ClientModel.sendAndWait().
   */
  @FXML
  public void handlePlaceBid() {
    ClientModel model = ClientModel.getInstance();
    boolean selfBid = isSellerSelfBidding(
        model.getUserId(), model.getUsername(), sellerId, sellerUsername);
    String rawText = bidAmountField != null ? bidAmountField.getText().trim() : "";
    BigDecimal amount = MoneyInputFormatter.parseAmount(rawText);

    BigDecimal effectiveMinStep = minIncrement;
    if (minNextBid != null && minNextBid.compareTo(currentPrice) > 0) {
      effectiveMinStep = minNextBid.subtract(currentPrice);
    }
    String error = validateManualBid(amount, currentPrice, effectiveMinStep, selfBid);
    if (error != null) {
      setLabelMessage(bidMessageLabel, error, true);
      return;
    }

    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(bidMessageLabel, "Chưa kết nối tới máy chủ để đặt giá!", true);
      return;
    }

    setButtonDisabled(placeBidButton, true);
    setLabelMessage(bidMessageLabel, "Đang gửi lệnh đặt giá...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);
        payload.put("amount", amount);

        Response res = model.sendAndWait(ActionType.PLACE_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(bidMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(
              bidMessageLabel,
              "Đặt giá thành công " + MoneyInputFormatter.formatCommaVnd(amount) + "!",
              false);
          Platform.runLater(() -> {
            if (bidAmountField != null) {
              bidAmountField.clear();
            }
          });
          loadAuctionDetailAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              bidMessageLabel,
              err != null && !err.isBlank() ? err : "Đặt giá không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(bidMessageLabel, "Thao tác đặt giá bị gián đoạn.", true);
      } finally {
        setButtonDisabled(placeBidButton, false);
      }
    }, "client-place-bid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra người dùng hiện tại có phải chủ phiên đấu giá (người bán) hay không.
   * Lý do: Ngăn người bán tự đặt giá phiên do mình tạo ra theo yêu cầu nghiệp vụ.
   * Triển khai: So khớp userId với sellerId hoặc username với sellerUsername.
   */
  public static boolean isSellerSelfBidding(
      String currentUserId, String currentUsername, String sellerId, String sellerUsername) {
    if (currentUserId != null && !currentUserId.isBlank() && currentUserId.equals(sellerId)) {
      return true;
    }
    return currentUsername != null
        && !currentUsername.isBlank()
        && sellerUsername != null
        && currentUsername.equalsIgnoreCase(sellerUsername);
  }

  /**
   * Mục tiêu: Kiểm tra tính hợp lệ của giá đặt thủ công.
   * Lý do: Tách logic kiểm tra thuần khỏi JavaFX để đảm bảo tính đúng đắn và dễ viết unit test.
   * Triển khai: Chặn tự đặt giá, kiểm tra số dương và đảm bảo giá đặt >= giá hiện tại + bước nhảy tối thiểu.
   */
  public static String validateManualBid(
      BigDecimal amount, BigDecimal currentPrice, BigDecimal minIncrement, boolean isSelfBid) {
    if (isSelfBid) {
      return "Bạn không thể đấu giá phiên của chính mình!";
    }
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      return "Vui lòng nhập số tiền đặt giá hợp lệ (> 0)!";
    }
    BigDecimal base = currentPrice != null ? currentPrice : BigDecimal.ZERO;
    BigDecimal step = (minIncrement != null && minIncrement.compareTo(BigDecimal.ZERO) > 0)
        ? minIncrement
        : BigDecimal.ONE;
    BigDecimal minRequired = base.add(step);
    if (amount.compareTo(minRequired) < 0) {
      return "Giá đặt tối thiểu phải từ " + MoneyInputFormatter.formatCommaVnd(minRequired) + "!";
    }
    return null;
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  protected void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá tối đa, bước nhảy và gửi lệnh SET_AUTO_BID bất đồng bộ lên Server.
   * Lý do: Cho phép người đấu giá cấu hình tự động nâng giá khi bị vượt mà không cần theo dõi liên tục.
   * Triển khai: Validate qua validateAutoBid(...), gửi payload JSON chứa auctionId, maxAmount, step trên luồng nền.
   */
  @FXML
  public void handleSetAutoBid() {
    ClientModel model = ClientModel.getInstance();
    boolean selfBid = isSellerSelfBidding(
        model.getUserId(), model.getUsername(), sellerId, sellerUsername);
    BigDecimal maxAmount = MoneyInputFormatter.parseAmount(
        autoBidMaxField != null ? autoBidMaxField.getText().trim() : "");
    BigDecimal stepAmount = MoneyInputFormatter.parseAmount(
        autoBidStepField != null ? autoBidStepField.getText().trim() : "");

    String error = validateAutoBid(maxAmount, stepAmount, currentPrice, minIncrement, selfBid);
    if (error != null) {
      setLabelMessage(autoBidMessageLabel, error, true);
      return;
    }

    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(autoBidMessageLabel, "Chưa kết nối tới máy chủ để đăng ký Auto-Bid!", true);
      return;
    }

    setButtonDisabled(setAutoBidButton, true);
    setLabelMessage(autoBidMessageLabel, "Đang đăng ký Auto-Bid...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);
        payload.put("maxAmount", maxAmount);
        if (stepAmount != null && stepAmount.compareTo(BigDecimal.ZERO) > 0) {
          payload.put("step", stepAmount);
        }

        Response res = model.sendAndWait(ActionType.SET_AUTO_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(autoBidMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(
              autoBidMessageLabel,
              "Đã bật Auto-Bid tối đa " + MoneyInputFormatter.formatCommaVnd(maxAmount) + "!",
              false);
          Platform.runLater(() -> {
            if (cancelAutoBidButton != null) {
              cancelAutoBidButton.setVisible(true);
              cancelAutoBidButton.setManaged(true);
            }
          });
        } else {
          String err = res.getMessage();
          setLabelMessage(
              autoBidMessageLabel,
              err != null && !err.isBlank() ? err : "Đăng ký Auto-Bid không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(autoBidMessageLabel, "Thao tác đăng ký Auto-Bid bị gián đoạn.", true);
      } finally {
        setButtonDisabled(setAutoBidButton, false);
      }
    }, "client-set-autobid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Gửi yêu cầu CANCEL_AUTO_BID bất đồng bộ để tắt chế độ tự động đặt giá.
   * Lý do: Cho phép người dùng chủ động dừng Auto-Bid bất cứ lúc nào trong phiên.
   * Triển khai: Chạy luồng nền gửi CANCEL_AUTO_BID qua ClientModel và ẩn nút Huỷ khi thành công.
   */
  @FXML
  public void handleCancelAutoBid() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(autoBidMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(cancelAutoBidButton, true);
    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.CANCEL_AUTO_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          setLabelMessage(autoBidMessageLabel, "Đã huỷ Auto-Bid cho phiên này.", false);
          Platform.runLater(() -> {
            if (cancelAutoBidButton != null) {
              cancelAutoBidButton.setVisible(false);
              cancelAutoBidButton.setManaged(false);
            }
          });
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể huỷ Auto-Bid!";
          setLabelMessage(autoBidMessageLabel, err, true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setButtonDisabled(cancelAutoBidButton, false);
      }
    }, "client-cancel-autobid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá tối đa và bước nhảy cho cấu hình Auto-Bid.
   * Lý do: Tách hàm kiểm tra thuần giúp đảm bảo giá tối đa cao hơn giá hiện tại và bước nhảy đủ tối thiểu.
   * Triển khai: Chặn tự đặt giá, kiểm tra maxAmount > currentPrice và step >= minIncrement nếu người dùng có nhập.
   */
  public static String validateAutoBid(
      BigDecimal maxAmount,
      BigDecimal stepAmount,
      BigDecimal currentPrice,
      BigDecimal minIncrement,
      boolean isSelfBid) {
    if (isSelfBid) {
      return "Bạn không thể bật Auto-Bid cho phiên của chính mình!";
    }
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      return "Vui lòng nhập giá tối đa hợp lệ (> 0)!";
    }
    BigDecimal base = currentPrice != null ? currentPrice : BigDecimal.ZERO;
    if (maxAmount.compareTo(base) <= 0) {
      return "Giá tối đa phải lớn hơn giá hiện tại (" + MoneyInputFormatter.formatCommaVnd(base) + ")!";
    }
    if (stepAmount != null) {
      if (stepAmount.compareTo(BigDecimal.ZERO) <= 0) {
        return "Bước nhảy phải lớn hơn 0!";
      }
      if (minIncrement != null
          && minIncrement.compareTo(BigDecimal.ZERO) > 0
          && stepAmount.compareTo(minIncrement) < 0) {
        return "Bước nhảy tối thiểu là " + MoneyInputFormatter.formatCommaVnd(minIncrement) + "!";
      }
    }
    return null;
  }

  /**
   * Mục tiêu: Gửi yêu cầu PAY_AUCTION thật lên Server để thanh toán phiên đấu giá đã thắng.
   * Lý do: Đồng bộ trạng thái PAID, trừ tiền & cộng doanh thu người bán thật trên Server thay vì giả lập cục bộ.
   * Triển khai: Chạy luồng nền gọi ClientModel.sendAndWait(PAY_AUCTION), cập nhật số dư ClientModel và trạng thái UI.
   */
  @FXML
  public void handlePayWinner() {
    if (paymentSettled) {
      return;
    }
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(bidMessageLabel, "Chưa kết nối tới máy chủ để thanh toán!", true);
      return;
    }
    setButtonDisabled(payNowButton, true);
    setButtonDisabled(forfeitButton, true);
    setLabelMessage(bidMessageLabel, "Đang gửi yêu cầu thanh toán...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.PAY_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(bidMessageLabel, "Máy chủ không phản hồi khi thanh toán.", true);
          setButtonDisabled(payNowButton, false);
          setButtonDisabled(forfeitButton, false);
          return;
        }
        if (res.isSuccess()) {
          paymentSettled = true;
          currentStatus = "PAID";
          if (res.getData() instanceof Map<?, ?> data) {
            BigDecimal updatedBalance = readBigDecimal(data, "balance");
            if (data.containsKey("balance")) {
              model.setBalance(updatedBalance);
            }
          }
          String okMsg = (res.getMessage() != null && !res.getMessage().isBlank())
              ? res.getMessage()
              : "Đã thanh toán thành công " + MoneyInputFormatter.formatCommaVnd(currentPrice) + "!";
          setLabelMessage(bidMessageLabel, okMsg, false);
          updateStatusBadgeAndCountdown();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              bidMessageLabel,
              err != null && !err.isBlank() ? err : "Thanh toán không thành công!",
              true);
          setButtonDisabled(payNowButton, false);
          setButtonDisabled(forfeitButton, false);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(bidMessageLabel, "Thao tác thanh toán bị gián đoạn.", true);
        setButtonDisabled(payNowButton, false);
        setButtonDisabled(forfeitButton, false);
      }
    }, "client-pay-auction-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Gửi yêu cầu FORFEIT_AUCTION thật lên Server để bỏ nhận hàng và chịu phí phạt 40% giá khởi điểm.
   * Lý do: Xử lý hoàn phần dư cho người thắng, cộng phí phạt cho người bán và chuyển trạng thái CANCELED trên Server.
   * Triển khai: Chạy luồng nền gọi ClientModel.sendAndWait(FORFEIT_AUCTION), cập nhật số dư ClientModel và thông báo mức phạt.
   */
  @FXML
  public void handleForfeitWinner() {
    if (paymentSettled) {
      return;
    }
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(bidMessageLabel, "Chưa kết nối tới máy chủ để bỏ nhận hàng!", true);
      return;
    }
    setButtonDisabled(payNowButton, true);
    setButtonDisabled(forfeitButton, true);
    setLabelMessage(bidMessageLabel, "Đang gửi yêu cầu bỏ nhận hàng...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.FORFEIT_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(bidMessageLabel, "Máy chủ không phản hồi khi gửi yêu cầu bỏ nhận hàng.", true);
          setButtonDisabled(payNowButton, false);
          setButtonDisabled(forfeitButton, false);
          return;
        }
        if (res.isSuccess()) {
          paymentSettled = true;
          currentStatus = "CANCELED";
          BigDecimal penalty = calculateForfeitPenalty(startingPrice);
          if (res.getData() instanceof Map<?, ?> data) {
            BigDecimal serverPenalty = readBigDecimal(data, "penalty");
            if (serverPenalty.compareTo(BigDecimal.ZERO) > 0) {
              penalty = serverPenalty;
            }
            if (data.containsKey("balance")) {
              model.setBalance(readBigDecimal(data, "balance"));
            }
          }
          setLabelMessage(
              bidMessageLabel,
              "Bạn đã bỏ nhận hàng và chịu phí phạt " + MoneyInputFormatter.formatCommaVnd(penalty) + ".",
              true);
          updateStatusBadgeAndCountdown();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              bidMessageLabel,
              err != null && !err.isBlank() ? err : "Không thể bỏ nhận hàng!",
              true);
          setButtonDisabled(payNowButton, false);
          setButtonDisabled(forfeitButton, false);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(bidMessageLabel, "Thao tác bỏ nhận hàng bị gián đoạn.", true);
        setButtonDisabled(payNowButton, false);
        setButtonDisabled(forfeitButton, false);
      }
    }, "client-forfeit-auction-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Định dạng tóm tắt các thuộc tính con (attributes) của sản phẩm từ Server để hiển thị cho Bidder. */
  public static String formatItemAttributesSummary(Object rawAttributes) {
    if (!(rawAttributes instanceof Map<?, ?> map) || map.isEmpty()) {
      return "";
    }
    List<String> parts = new ArrayList<>();
    appendAttr(parts, map, "brand", "Thương hiệu");
    appendAttr(parts, map, "make", "Hãng xe");
    appendAttr(parts, map, "model", "Mẫu mã");
    appendAttr(parts, map, "warrantyMonths", "Bảo hành (tháng)");
    appendAttr(parts, map, "artist", "Tác giả");
    appendAttr(parts, map, "yearCreated", "Năm sáng tác");
    appendAttr(parts, map, "medium", "Chất liệu");
    appendAttr(parts, map, "year", "Năm SX");
    appendAttr(parts, map, "mileageKm", "Số km");
    return String.join(" · ", parts);
  }

  /** Thêm một cặp nhãn-giá trị thuộc tính hợp lệ vào danh sách hiển thị. */
  private static void appendAttr(List<String> parts, Map<?, ?> map, String key, String label) {
    Object val = map.get(key);
    if (val != null && !val.toString().isBlank()) {
      String text = val.toString().trim();
      if (val instanceof Double d && Math.floor(d) == d) {
        text = String.valueOf(d.longValue());
      }
      parts.add(label + ": " + text);
    }
  }

  /**
   * Mục tiêu: Hủy theo dõi phiên hiện tại và điều hướng quay lại màn hình danh sách phiên đấu giá.
   * Lý do: Tránh nhận thông báo push thừa sau khi người dùng đã rời khỏi phòng đấu giá.
   * Triển khai: Gửi UNWATCH_AUCTION qua ClientModel và gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    stopCountdownTimer();
    unregisterRealtimePushHandlers();
    ClientModel model = ClientModel.getInstance();
    if (auctionId != null && !auctionId.isBlank() && model.isConnected()) {
      Map<String, Object> payload = new HashMap<>();
      payload.put("auctionId", auctionId);
      model.sendRequest(ActionType.UNWATCH_AUCTION.name(), payload);
    }
    ClientApp.switchScene("auction_list.fxml");
  }

  /** Hiển thị thông báo lỗi hoặc thành công lên Label an toàn trên JavaFX Application Thread. */
  protected void setLabelMessage(Label target, String message, boolean isError) {
    Platform.runLater(() -> {
      if (target == null) {
        return;
      }
      target.getStyleClass().removeAll("text-error", "text-success");
      target.getStyleClass().add(isError ? "text-error" : "text-success");
      target.setText(message != null ? message : "");
    });
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<?, ?> map, String... keys) {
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
  protected static BigDecimal readBigDecimal(Map<?, ?> map, String... keys) {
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

  /** Đọc giá trị số nguyên từ Map theo danh sách khóa ưu tiên. */
  protected static int readInt(Map<?, ?> map, String... keys) {
    if (map == null) {
      return 0;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val instanceof Number num) {
        return num.intValue();
      }
      if (val != null) {
        try {
          return (int) Double.parseDouble(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return 0;
  }
}
