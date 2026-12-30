package org.eclipse.tradista.commercial.commercial.ui.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.commercial.commercial.model.CommercialTrade;
import org.eclipse.tradista.commercial.commercial.model.CommercialTrade.CommercialCashFlow;
import org.eclipse.tradista.commercial.commercial.service.CommercialPricerBusinessDelegate;
import org.eclipse.tradista.commercial.commercial.service.CommercialTradeBusinessDelegate;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.ui.controller.TradistaBookPieChart;
import org.eclipse.tradista.core.cashflow.model.CashFlow;
import org.eclipse.tradista.core.cashflow.ui.controller.CashFlowProperty;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.controller.TradistaControllerAdapter;
import org.eclipse.tradista.core.common.ui.util.TradistaGUIUtil;
import org.eclipse.tradista.core.common.ui.view.TradistaAlert;
import org.eclipse.tradista.core.common.ui.view.TradistaEditingCell;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.marketdata.model.InterestRateCurve;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.ui.controller.QuoteProperty;
import org.eclipse.tradista.core.pricing.pricer.Parameterizable;
import org.eclipse.tradista.core.pricing.pricer.Pricer;
import org.eclipse.tradista.core.pricing.pricer.PricerMeasure;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.eclipse.tradista.core.pricing.service.PricerBusinessDelegate;
import org.eclipse.tradista.core.trade.model.Trade;
import org.eclipse.tradista.core.transfer.model.Transfer;
import org.eclipse.tradista.core.transfer.model.TransferPurpose;
import org.eclipse.tradista.core.transfer.service.TransferBusinessDelegate;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.service.WorkflowBusinessDelegate;
import org.eclipse.tradista.core.workflow.ui.view.WorkflowActionsPane;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.ComboBoxTableCell;

/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 * 
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/

public class CommercialTradeDefinitionController extends TradistaControllerAdapter {

	@FXML
	private TradistaBookPieChart bookChartPane;
	@FXML
	private ComboBox<PricingParameter> pricingParameter;
	@FXML
	private ComboBox<PricerMeasure> pricingMeasure;
	@FXML
	private ComboBox<String> pricingMethod;
	@FXML
	private ComboBox<Currency> pricingCurrency;
	@FXML
	private DatePicker pricingDate;
	@FXML
	private DatePicker quoteDate;
	@FXML
	private ComboBox<QuoteSet> quoteSet;
	@FXML
	private CheckBox realTime;
	@FXML
	private Label cfPricingDate;
	@FXML
	private Label cfDiscountCurve;
	@FXML
	private Label pricerLabel;
	@FXML
	private Label pricerQuoteSetLabel;
	@FXML
	private Label pricerResultLabel;
	@FXML
	private TableView<QuoteProperty> quotesTable;
	@FXML
	private TableColumn<QuoteProperty, String> quoteName;
	@FXML
	private TableColumn<QuoteProperty, String> quoteDateCol;
	@FXML
	private TableColumn<QuoteProperty, String> quoteType;
	@FXML
	private TableColumn<QuoteProperty, String> quoteBid;
	@FXML
	private TableColumn<QuoteProperty, String> quoteAsk;
	@FXML
	private TableColumn<QuoteProperty, String> quoteOpen;
	@FXML
	private TableColumn<QuoteProperty, String> quoteClose;
	@FXML
	private TableColumn<QuoteProperty, String> quoteHigh;
	@FXML
	private TableColumn<QuoteProperty, String> quoteLow;
	@FXML
	private TableColumn<QuoteProperty, String> quoteLast;
	@FXML
	private TableColumn<QuoteProperty, String> quoteEnteredDate;
	@FXML
	private TableColumn<QuoteProperty, String> quoteSourceName;
	@FXML
	private TableView<CashFlowProperty> generatedCashFlowsTable;
	@FXML
	private TableColumn<CashFlowProperty, String> cfDate;
	@FXML
	private TableColumn<CashFlowProperty, String> cfPurpose;
	@FXML
	private TableColumn<CashFlowProperty, String> cfDirection;
	@FXML
	private TableColumn<CashFlowProperty, String> cfAmount;
	@FXML
	private TableColumn<CashFlowProperty, String> cfCurrency;
	@FXML
	private TableColumn<CashFlowProperty, String> cfDiscountedAmount;
	@FXML
	private TableColumn<CashFlowProperty, String> cfDiscountFactor;
	@FXML
	private TextField loadTradeId;
	@FXML
	private Label tradeIdLabel;
	@FXML
	private ComboBox<Book> book;
	@FXML
	private Label bookValueLabel;
	@FXML
	private ComboBox<LegalEntity> counterparty;
	@FXML
	private Label counterpartyValueLabel;
	@FXML
	private ComboBox<Currency> currency;
	@FXML
	private Label currencyValueLabel;
	@FXML
	private ComboBox<Trade.Direction> buySell;
	@FXML
	private Label buySellValueLabel;
	@FXML
	private TextField documentReference;
	@FXML
	private Label documentReferenceValueLabel;
	@FXML
	private DatePicker tradeDate;
	@FXML
	private Label tradeDateValueLabel;
	@FXML
	private Label statusTitleLabel;

	@FXML
	private Label statusLabel;

	@FXML
	private WorkflowActionsPane workflowActionsPane;

	@FXML
	private Button copyButton;

	@FXML
	private TableView<CommercialCashFlowRow> cashFlowsTable;
	@FXML
	private TableColumn<CommercialCashFlowRow, LocalDate> settlementDateCol;
	@FXML
	private TableColumn<CommercialCashFlowRow, String> amountCol;
	@FXML
	private TableColumn<CommercialCashFlowRow, Transfer.Status> transferStatusCol;

	@FXML
	private Button addRowButton;
	@FXML
	private Button removeRowButton;
	@FXML
	private Button generateCashFlowsButton;

	private CommercialTradeBusinessDelegate commercialTradeBusinessDelegate;
	private CommercialPricerBusinessDelegate commercialPricerBusinessDelegate;
	private PricerBusinessDelegate pricerBusinessDelegate;
	private TransferBusinessDelegate transferBusinessDelegate;

	private WorkflowBusinessDelegate workflowBusinessDelegate;
	private CommercialTrade trade;
	private ObservableList<CommercialCashFlowRow> cashFlowRows = FXCollections.observableArrayList();

	@FXML
	public void initialize() {
		commercialTradeBusinessDelegate = new CommercialTradeBusinessDelegate();
		commercialPricerBusinessDelegate = new CommercialPricerBusinessDelegate();
		pricerBusinessDelegate = new PricerBusinessDelegate();
		transferBusinessDelegate = new TransferBusinessDelegate();
		workflowBusinessDelegate = new WorkflowBusinessDelegate();
		workflowActionsPane.setOnAction(this::saveWithAction);
		updateStatusAndActions(null);

		cfDate.setCellValueFactory(cellData -> cellData.getValue().getDate());
		cfPurpose.setCellValueFactory(cellData -> cellData.getValue().getPurpose());
		cfDirection.setCellValueFactory(cellData -> cellData.getValue().getDirection());
		cfAmount.setCellValueFactory(cellData -> cellData.getValue().getAmount());
		cfCurrency.setCellValueFactory(cellData -> cellData.getValue().getCurrency());
		cfDiscountedAmount.setCellValueFactory(cellData -> cellData.getValue().getDiscountedAmount());
		cfDiscountFactor.setCellValueFactory(cellData -> cellData.getValue().getDiscountFactor());

		quoteName.setCellValueFactory(cellData -> cellData.getValue().getName());
		quoteDateCol.setCellValueFactory(cellData -> cellData.getValue().getDate());
		quoteType.setCellValueFactory(cellData -> cellData.getValue().getType());
		quoteBid.setCellValueFactory(cellData -> cellData.getValue().getBid());
		quoteAsk.setCellValueFactory(cellData -> cellData.getValue().getAsk());
		quoteOpen.setCellValueFactory(cellData -> cellData.getValue().getOpen());
		quoteClose.setCellValueFactory(cellData -> cellData.getValue().getClose());
		quoteHigh.setCellValueFactory(cellData -> cellData.getValue().getHigh());
		quoteLow.setCellValueFactory(cellData -> cellData.getValue().getLow());
		quoteLast.setCellValueFactory(cellData -> cellData.getValue().getLast());
		quoteEnteredDate.setCellValueFactory(cellData -> cellData.getValue().getEnteredDate());
		quoteSourceName.setCellValueFactory(cellData -> cellData.getValue().getSourceName());

		TradistaGUIUtil.fillBookComboBox(book);
		TradistaGUIUtil.fillCounterpartyComboBox(counterparty);
		TradistaGUIUtil.fillQuoteSetComboBox(quoteSet);

		pricingMeasure.getSelectionModel().selectedItemProperty().addListener((_, _, newPricerMeasure) -> {
			// newPricerMeasure is null when we do "setItems" in
			// the first call of the refresh method
			if (newPricerMeasure != null) {
				TradistaGUIUtil.fillComboBox(pricerBusinessDelegate.getAllPricingMethods(newPricerMeasure),
						pricingMethod);
			}
		});

		TradistaGUIUtil.fillCurrencyComboBox(currency, pricingCurrency);

		pricingParameter.getSelectionModel().selectedItemProperty().addListener((_, _, newPricingParam) -> {
			// newPricingParam is null when we do "setItems" in
			// the first call of the refresh method
			if (newPricingParam != null) {
				Pricer pricer = null;
				try {
					pricer = pricerBusinessDelegate.getPricer(CommercialTrade.COMMERCIAL, newPricingParam);
				} catch (TradistaBusinessException _) {
					// Will never happen in this case.
				}
				TradistaGUIUtil.fillComboBox(pricer.getPricerMeasures(), pricingMeasure);
				pricerLabel.setText(pricer.getClass().getAnnotation(Parameterizable.class).name());
				pricerQuoteSetLabel.setText(newPricingParam.getQuoteSet().getName());

				if (currency.getValue() != null) {
					InterestRateCurve discountCurve = newPricingParam.getDiscountCurve(currency.getValue());
					if (discountCurve != null) {
						cfDiscountCurve.setText(discountCurve.getName());
						TradistaGUIUtil.unapplyWarningStyle(cfDiscountCurve);
					} else {
						cfDiscountCurve.setText(String.format(
								"Pricing Parameters Set '%s' doesn't contain a discount curve for currency %s.",
								newPricingParam.getName(), currency.getValue()));
						TradistaGUIUtil.applyWarningStyle(cfDiscountCurve);
					}
				}
			}
		});

		TradistaGUIUtil.fillPricingParameterComboBox(pricingParameter);

		currency.valueProperty().addListener((_, _, _) -> {
			updateDiscountCurveLabel();
			fillFxQuotesTable();
		});
		quoteSet.valueProperty().addListener((_, _, _) -> fillFxQuotesTable());
		quoteDate.valueProperty().addListener((_, _, _) -> fillFxQuotesTable());
		pricingDate.setValue(LocalDate.now(ZoneId.systemDefault()));
		cfPricingDate.setText(TradistaGUIUtil.formatDate(pricingDate.getValue()));
		pricingDate.valueProperty()
				.addListener((_, _, newDate) -> cfPricingDate.setText(TradistaGUIUtil.formatDate(newDate)));
		quoteDate.setValue(LocalDate.now(ZoneId.systemDefault()));
		fillFxQuotesTable();

		book.valueProperty().addListener((_, _, newBook) -> {
			if (newBook != null) {
				bookChartPane.updateBookChart(newBook);
			}
		});
		if (book.getValue() != null) {
			bookChartPane.updateBookChart(book.getValue());
		}

		buySell.setItems(FXCollections.observableArrayList(Trade.Direction.BUY, Trade.Direction.SELL));
		buySell.getSelectionModel().selectFirst();
		tradeDate.setValue(LocalDate.now(ZoneId.systemDefault()));

		cashFlowsTable.setEditable(true);
		cashFlowsTable.setItems(cashFlowRows);

		settlementDateCol.setCellValueFactory(cellData -> cellData.getValue().settlementDateProperty());
		settlementDateCol.setCellFactory(_ -> new DatePickerCell());
		settlementDateCol
				.setOnEditCommit(event -> event.getRowValue().settlementDateProperty().set(event.getNewValue()));

		amountCol.setCellValueFactory(cellData -> new SimpleStringProperty(
				TradistaGUIUtil.formatAmount(cellData.getValue().amountProperty().get())));
		amountCol.setCellFactory(_ -> new TradistaEditingCell<>());
		amountCol.setOnEditCommit(event -> {
			try {
				event.getRowValue().amountProperty().set(TradistaGUIUtil.parseAmount(event.getNewValue(), "Amount"));
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
				cashFlowsTable.refresh();
			}
		});
		transferStatusCol.setCellValueFactory(cellData -> cellData.getValue().transferStatusProperty());
		transferStatusCol.setCellFactory(_ -> new ComboBoxTableCell<>(Transfer.Status.KNOWN, Transfer.Status.SETTLED) {
			@Override
			public void startEdit() {
				CommercialCashFlowRow row = getTableRow() != null ? getTableRow().getItem() : null;
				if (row != null && row.getTransferStatus() == Transfer.Status.SETTLED) {
					return;
				}
				super.startEdit();
			}
		});
		transferStatusCol.setOnEditCommit(event -> {
			CommercialCashFlowRow row = event.getRowValue();
			row.setTransferStatus(event.getNewValue());
			if (row.getTransfer() != null) {
				row.getTransfer().setStatus(event.getNewValue());
				try {
					transferBusinessDelegate.saveTransfers(List.of(row.getTransfer()));
				} catch (TradistaBusinessException _) {
					// Handle error in status bar / alert
				}
			}
			cashFlowsTable.refresh();
		});
		cashFlowsTable.setRowFactory(_ -> new javafx.scene.control.TableRow<>() {
			@Override
			protected void updateItem(CommercialCashFlowRow item, boolean empty) {
				super.updateItem(item, empty);
				TradistaGUIUtil.applyTransferStatusStyle(this,
						(empty || item == null) ? null : item.getTransferStatus());
			}
		});
	}

	private static class DatePickerCell extends TableCell<CommercialCashFlowRow, LocalDate> {

		private DatePicker datePicker;

		@Override
		public void startEdit() {
			if (!isEmpty()) {
				super.startEdit();
				createDatePicker();
				setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
				setGraphic(datePicker);
			}
		}

		@Override
		public void cancelEdit() {
			super.cancelEdit();
			setContentDisplay(ContentDisplay.TEXT_ONLY);
			setText(TradistaGUIUtil.formatDate(getItem()));
			setGraphic(null);
		}

		@Override
		protected void updateItem(LocalDate item, boolean empty) {
			super.updateItem(item, empty);
			if (empty) {
				setText(null);
				setGraphic(null);
			} else if (isEditing()) {
				if (datePicker != null) {
					datePicker.setValue(item);
				}
				setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
				setGraphic(datePicker);
			} else {
				setContentDisplay(ContentDisplay.TEXT_ONLY);
				setText(TradistaGUIUtil.formatDate(item));
				setGraphic(null);
			}
		}

		private void createDatePicker() {
			datePicker = new DatePicker();
			if (getItem() != null) {
				datePicker.setValue(getItem());
			}
			datePicker.focusedProperty().addListener((_, _, nv) -> {
				if (Boolean.FALSE.equals(nv) && isEditing()) {
					commitEdit(datePicker.getValue());
				}
			});
			datePicker.setMaxWidth(Double.MAX_VALUE);
		}
	}

	@FXML
	private void addEmptyRow() {
		CommercialCashFlowRow row = new CommercialCashFlowRow(LocalDate.now(ZoneId.systemDefault()).plusDays(30),
				BigDecimal.ZERO, Transfer.Status.KNOWN, null);
		cashFlowRows.add(row);
	}

	@FXML
	private void removeSelectedRow() {
		CommercialCashFlowRow selected = cashFlowsTable.getSelectionModel().getSelectedItem();
		if (selected != null) {
			cashFlowRows.remove(selected);
		}
	}

	@FXML
	private void generateCashFlows() {
		try {
			buildTrade();
			LocalDate date = pricingDate.getValue() != null ? pricingDate.getValue() : LocalDate.now();
			List<CashFlow> cashFlows = commercialPricerBusinessDelegate.generateCashFlows(trade,
					pricingParameter.getValue(), date);
			if (cashFlows != null) {
				generatedCashFlowsTable.setItems(
						FXCollections.observableArrayList(CashFlowProperty.toCashFlowPropertyList(cashFlows)));
				generateCashFlowsButton.setText("Refresh");
			}
		} catch (TradistaBusinessException | TradistaTechnicalException e) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, e.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	private void price() {
		try {
			buildTrade();
			BigDecimal npv = commercialPricerBusinessDelegate.npvDiscountedCashFlow(pricingParameter.getValue(), trade,
					pricingCurrency.getValue(), pricingDate.getValue());
			pricerResultLabel.setText(TradistaGUIUtil.formatAmount(npv));
		} catch (TradistaBusinessException | TradistaTechnicalException e) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, e.getMessage());
			alert.showAndWait();
		}
	}

	private void saveWithAction(String action) {
		String actionLabel = WorkflowActionsPane.formatActionLabel(action);
		TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
		confirmation.setTitle(actionLabel + " Trade");
		confirmation.setHeaderText(actionLabel + " Trade");
		confirmation.setContentText("Do you want to apply action '" + actionLabel + "' to this Trade?");

		Optional<ButtonType> result = confirmation.showAndWait();
		if (result.isPresent() && result.get() == ButtonType.OK) {
			try {
				long id;
				if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
					buildTrade();
					id = commercialTradeBusinessDelegate.saveCommercialTrade(trade);
					trade = commercialTradeBusinessDelegate.getCommercialTradeById(id);
				} else {
					if (trade == null || trade.getId() <= 0) {
						throw new TradistaBusinessException("Please load a trade before applying an action.");
					}
					if (hasUnsavedModifications(trade)) {
						throw new TradistaBusinessException(String.format(
								"This trade has unsaved modifications. Please click 'Update' before applying '%s'.",
								actionLabel));
					}
					trade = commercialTradeBusinessDelegate.applyAction(trade.getId(), action);
					id = trade.getId();
				}
				tradeIdLabel.setText(String.valueOf(id));
				updateStatusAndActions(trade);
				loadTransfersForTrade(id);
			} catch (TradistaBusinessException | TradistaTechnicalException tbe) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, tbe.getMessage());
				alert.showAndWait();
			}
		}
	}

	@FXML
	private void load() {
		long id = 0;
		try {
			try {
				if (loadTradeId.getText() != null && !loadTradeId.getText().isBlank()) {
					id = Long.parseLong(loadTradeId.getText().trim());
				} else {
					throw new TradistaBusinessException("Please specify a trade id.");
				}
			} catch (NumberFormatException _) {
				throw new TradistaBusinessException(
						String.format("The trade id is incorrect: %s", loadTradeId.getText()));
			}

			CommercialTrade loadedTrade = commercialTradeBusinessDelegate.getCommercialTradeById(id);
			if (loadedTrade == null) {
				throw new TradistaBusinessException(String.format("The %s trade %s was not found.",
						CommercialTrade.COMMERCIAL, loadTradeId.getText()));
			}
			trade = loadedTrade;
			tradeIdLabel.setText(String.valueOf(trade.getId()));
			book.setValue(trade.getBook());
			counterparty.setValue(trade.getCounterparty());
			currency.setValue(trade.getCurrency());
			buySell.setValue(trade.isBuy() ? Trade.Direction.BUY : Trade.Direction.SELL);
			documentReference.setText(trade.getDocumentReference());
			tradeDate.setValue(trade.getTradeDate());
			updateStatusAndActions(trade);
			loadTransfersForTrade(trade.getId());
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	private void copy() {
		TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
		confirmation.setTitle("Copy Trade");
		confirmation.setHeaderText("Copy Trade");
		confirmation.setContentText("Do you want to copy this Trade?");
		long oldTradeId = 0;
		Optional<ButtonType> result = confirmation.showAndWait();
		if (result.isPresent() && result.get() == ButtonType.OK) {
			try {
				buildTrade();
				oldTradeId = trade.getId();
				trade.setId(0);
				trade.setStatus(workflowBusinessDelegate.getInitialStatus(CommercialTrade.COMMERCIAL));
				long id = commercialTradeBusinessDelegate.saveCommercialTrade(trade);
				trade = commercialTradeBusinessDelegate.getCommercialTradeById(id);
				tradeIdLabel.setText(String.valueOf(id));
				updateStatusAndActions(trade);
				loadTransfersForTrade(id);
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				if (trade != null) {
					trade.setId(oldTradeId);
				}
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
		}
	}

	@FXML
	public void refresh() {
		TradistaGUIUtil.fillBookComboBox(book);
		TradistaGUIUtil.fillCounterpartyComboBox(counterparty);
		TradistaGUIUtil.fillCurrencyComboBox(currency, pricingCurrency);
		TradistaGUIUtil.fillQuoteSetComboBox(quoteSet);
		if (book.getValue() != null) {
			bookChartPane.updateBookChart(book.getValue());
		}
	}

	@FXML
	@Override
	public void clear() {
		trade = null;
		loadTradeId.clear();
		tradeIdLabel.setText(StringUtils.EMPTY);
		book.getSelectionModel().selectFirst();
		counterparty.getSelectionModel().selectFirst();
		currency.getSelectionModel().selectFirst();
		buySell.getSelectionModel().selectFirst();
		documentReference.clear();
		tradeDate.setValue(LocalDate.now(ZoneId.systemDefault()));
		pricingDate.setValue(LocalDate.now(ZoneId.systemDefault()));
		cfPricingDate.setText(TradistaGUIUtil.formatDate(pricingDate.getValue()));
		pricerResultLabel.setText(StringUtils.EMPTY);
		updateStatusAndActions(null);
		cashFlowRows.clear();
		generatedCashFlowsTable.getItems().clear();
		generateCashFlowsButton.setText("Generate");
	}

	private void updateStatusAndActions(CommercialTrade currentTrade) {
		boolean isSaved = currentTrade != null && currentTrade.getId() > 0 && currentTrade.getStatus() != null;
		copyButton.setDisable(!isSaved);
		setNodeVisible(statusTitleLabel, isSaved);
		setNodeVisible(statusLabel, isSaved);
		if (!isSaved) {
			statusLabel.setText(StringUtils.EMPTY);
			try {
				Status initialStatus = workflowBusinessDelegate.getInitialStatus(CommercialTrade.COMMERCIAL);
				CommercialTrade draftTrade = CommercialTrade.builder().workflow(CommercialTrade.COMMERCIAL)
						.status(initialStatus).build();
				workflowActionsPane.update(draftTrade);
				setFormEditable(workflowActionsPane.isEditable(draftTrade));
			} catch (TradistaBusinessException | TradistaTechnicalException _) {
				workflowActionsPane.update(null);
				setFormEditable(false);
			}
			return;
		}
		statusLabel.setText(currentTrade.getStatus().getName());
		workflowActionsPane.update(currentTrade);
		setFormEditable(workflowActionsPane.isEditable(currentTrade));
	}

	private void setFormEditable(boolean editable) {
		setNodeVisible(book, editable);
		setNodeVisible(counterparty, editable);
		setNodeVisible(currency, editable);
		setNodeVisible(buySell, editable);
		setNodeVisible(documentReference, editable);
		setNodeVisible(tradeDate, editable);
		setNodeVisible(addRowButton, editable);
		setNodeVisible(removeRowButton, editable);

		if (!editable) {
			bookValueLabel.setText(book.getValue() != null ? book.getValue().toString() : StringUtils.EMPTY);
			counterpartyValueLabel
					.setText(counterparty.getValue() != null ? counterparty.getValue().toString() : StringUtils.EMPTY);
			currencyValueLabel
					.setText(currency.getValue() != null ? currency.getValue().toString() : StringUtils.EMPTY);
			buySellValueLabel.setText(buySell.getValue() != null ? buySell.getValue().toString() : StringUtils.EMPTY);
			documentReferenceValueLabel.setText(StringUtils.defaultString(documentReference.getText()));
			tradeDateValueLabel.setText(tradeDate.getValue() != null ? TradistaGUIUtil.formatDate(tradeDate.getValue())
					: StringUtils.EMPTY);
		}
		setNodeVisible(bookValueLabel, !editable);
		setNodeVisible(counterpartyValueLabel, !editable);
		setNodeVisible(currencyValueLabel, !editable);
		setNodeVisible(buySellValueLabel, !editable);
		setNodeVisible(documentReferenceValueLabel, !editable);
		setNodeVisible(tradeDateValueLabel, !editable);
		cashFlowsTable.setEditable(editable);
	}

	private boolean hasUnsavedModifications(CommercialTrade loadedTrade) {
		if (loadedTrade == null) {
			return false;
		}
		boolean headerChanged = !Objects.equals(loadedTrade.getBook(), book.getValue())
				|| !Objects.equals(loadedTrade.getCounterparty(), counterparty.getValue())
				|| !Objects.equals(loadedTrade.getCurrency(), currency.getValue())
				|| loadedTrade.isBuy() != (buySell.getValue() == Trade.Direction.BUY)
				|| !Objects.equals(StringUtils.trimToNull(loadedTrade.getDocumentReference()),
						StringUtils.trimToNull(documentReference.getText()))
				|| !Objects.equals(loadedTrade.getTradeDate(), tradeDate.getValue());
		if (headerChanged) {
			return true;
		}
		List<CommercialCashFlow> savedItems = loadedTrade.getItems();
		int savedSize = savedItems != null ? savedItems.size() : 0;
		if (savedSize != cashFlowRows.size()) {
			return true;
		}
		for (int i = 0; i < savedSize; i++) {
			CommercialCashFlow saved = savedItems.get(i);
			CommercialCashFlowRow row = cashFlowRows.get(i);
			boolean sameAmount = (saved.getAmount() == null && row.getAmount() == null) || (saved.getAmount() != null
					&& row.getAmount() != null && saved.getAmount().compareTo(row.getAmount()) == 0);
			if (!Objects.equals(saved.getSettlementDate(), row.getSettlementDate()) || !sameAmount) {
				return true;
			}
		}
		return false;
	}

	private void fillFxQuotesTable() {
		// TODO: Use a PO-level default currency once available to display FX quotes
		// between the trade currency and the PO default currency.
		if (quotesTable != null && quotesTable.getItems() != null) {
			quotesTable.getItems().clear();
		}
	}

	private void updateDiscountCurveLabel() {
		PricingParameter pp = pricingParameter.getValue();
		Currency curr = currency.getValue();
		if (pp != null && curr != null && pp.getDiscountCurves() != null) {
			InterestRateCurve curve = pp.getDiscountCurves().get(curr);
			if (curve != null) {
				cfDiscountCurve.setText(curve.getName());
				TradistaGUIUtil.unapplyWarningStyle(cfDiscountCurve);
				return;
			}
			cfDiscountCurve.setText(
					String.format("Pricing Parameters Set '%s' doesn't contain a discount curve for currency %s.",
							pp.getName(), curr));
			TradistaGUIUtil.applyWarningStyle(cfDiscountCurve);
		} else {
			cfDiscountCurve.setText(StringUtils.EMPTY);
			TradistaGUIUtil.unapplyWarningStyle(cfDiscountCurve);
		}
	}

	private void setNodeVisible(Node node, boolean visible) {
		if (node != null) {
			node.setVisible(visible);
			node.setManaged(visible);
		}
	}

	private void buildTrade() {
		CommercialTrade.Builder builder = (trade != null) ? trade.toBuilder() : CommercialTrade.builder();
		builder.book(book.getValue()).counterparty(counterparty.getValue()).currency(currency.getValue())
				.buySell(buySell.getValue() == Trade.Direction.BUY).documentReference(documentReference.getText())
				.tradeDate(tradeDate.getValue()).workflow(CommercialTrade.COMMERCIAL);
		if (trade == null || trade.getStatus() == null) {
			try {
				builder.status(workflowBusinessDelegate.getInitialStatus(CommercialTrade.COMMERCIAL));
			} catch (TradistaBusinessException e) {
				// Ignore if workflow is not configured
			}
		}

		List<CommercialCashFlow> items = new ArrayList<>();
		for (CommercialCashFlowRow row : cashFlowRows) {
			CommercialCashFlow item = new CommercialCashFlow();
			item.setSettlementDate(row.getSettlementDate());
			item.setAmount(row.getAmount());
			item.setSettled(row.getTransferStatus() == Transfer.Status.SETTLED);
			items.add(item);
		}
		builder.items(items);
		trade = builder.build();
	}

	private void loadTransfersForTrade(long tradeId) {
		cashFlowRows.clear();
		List<Transfer> transfers = null;
		try {
			transfers = transferBusinessDelegate.getTransfersByTradeIdAndPurpose(tradeId,
					TransferPurpose.CASH_SETTLEMENT, false);
		} catch (TradistaBusinessException e) {
			// Handle error
		}
		if (trade != null && trade.getItems() != null) {
			List<Transfer> matchedTransfers = new ArrayList<>();
			for (CommercialCashFlow item : trade.getItems()) {
				Transfer matchedTransfer = findMatchingTransfer(transfers, item, matchedTransfers);
				if (matchedTransfer != null) {
					matchedTransfers.add(matchedTransfer);
				}
				Transfer.Status status = item.isSettled() ? Transfer.Status.SETTLED
						: (matchedTransfer != null ? matchedTransfer.getStatus() : Transfer.Status.KNOWN);
				cashFlowRows.add(
						new CommercialCashFlowRow(item.getSettlementDate(), item.getAmount(), status, matchedTransfer));
			}
		}
	}

	private Transfer findMatchingTransfer(List<Transfer> transfers, CommercialCashFlow item,
			List<Transfer> matchedTransfers) {
		if (transfers == null || item.getSettlementDate() == null) {
			return null;
		}
		for (Transfer transfer : transfers) {
			if (!matchedTransfers.contains(transfer) && transfer.getStatus() != Transfer.Status.CANCELED
					&& item.getSettlementDate().equals(transfer.getSettlementDate())) {
				return transfer;
			}
		}
		return null;
	}

	public static class CommercialCashFlowRow {
		private final ObjectProperty<LocalDate> settlementDate = new SimpleObjectProperty<>();
		private final ObjectProperty<BigDecimal> amount = new SimpleObjectProperty<>();
		private final ObjectProperty<Transfer.Status> transferStatus = new SimpleObjectProperty<>();
		private Transfer transfer;

		public CommercialCashFlowRow(LocalDate settlementDate, BigDecimal amount, Transfer.Status transferStatus,
				Transfer transfer) {
			this.settlementDate.set(settlementDate);
			this.amount.set(amount);
			this.transferStatus.set(transferStatus);
			this.transfer = transfer;
		}

		public LocalDate getSettlementDate() {
			return settlementDate.get();
		}

		public ObjectProperty<LocalDate> settlementDateProperty() {
			return settlementDate;
		}

		public BigDecimal getAmount() {
			return amount.get();
		}

		public ObjectProperty<BigDecimal> amountProperty() {
			return amount;
		}

		public Transfer.Status getTransferStatus() {
			return transferStatus.get();
		}

		public void setTransferStatus(Transfer.Status status) {
			this.transferStatus.set(status);
		}

		public ObjectProperty<Transfer.Status> transferStatusProperty() {
			return transferStatus;
		}

		public Transfer getTransfer() {
			return transfer;
		}
	}

}