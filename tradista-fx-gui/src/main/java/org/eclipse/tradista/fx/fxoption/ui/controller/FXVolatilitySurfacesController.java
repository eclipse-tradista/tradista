package org.eclipse.tradista.fx.fxoption.ui.controller;

import static org.eclipse.tradista.core.common.ui.util.TradistaGUIConstants.VOLATILITY;
import static org.eclipse.tradista.fx.fxoption.ui.util.FXOptionUIConstants.DELTA;

import java.math.BigDecimal;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.util.TradistaGUIUtil;
import org.eclipse.tradista.core.common.ui.view.TradistaAlert;
import org.eclipse.tradista.core.common.ui.view.TradistaCopyDialog;
import org.eclipse.tradista.core.common.ui.view.TradistaEditingCell;
import org.eclipse.tradista.core.common.ui.view.TradistaSaveConfirmationDialog;
import org.eclipse.tradista.core.common.ui.view.TradistaTextInputDialog;
import org.eclipse.tradista.core.common.util.ClientUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.SurfacePoint;
import org.eclipse.tradista.core.marketdata.ui.controller.TradistaVolatilitySurfaceController;
import org.eclipse.tradista.core.marketdata.ui.view.SurfacePointProperty;
import org.eclipse.tradista.fx.common.ui.util.TradistaFXGUIUtil;
import org.eclipse.tradista.fx.fxoption.model.FXOptionTrade;
import org.eclipse.tradista.fx.fxoption.model.FXVolatilitySurface;
import org.eclipse.tradista.fx.fxoption.service.FXVolatilitySurfaceBusinessDelegate;
import org.eclipse.tradista.fx.fxoption.ui.view.FXVolatilitySurfaceCreatorDialog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/********************************************************************************
 * Copyright (c) 2016 Olivier Asuncion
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

public class FXVolatilitySurfacesController extends TradistaVolatilitySurfaceController {

	private static final Logger logger = LoggerFactory.getLogger(FXVolatilitySurfacesController.class);

	@FXML
	private TableView<SurfacePointProperty> pointsTable;

	@FXML
	private TableColumn<SurfacePointProperty, String> pointOptionExpiry;

	@FXML
	private TableColumn<SurfacePointProperty, String> pointDelta;

	@FXML
	private TableColumn<SurfacePointProperty, String> pointVolatility;

	@FXML
	private ComboBox<FXVolatilitySurface> volatilitySurface;

	@FXML
	private Button saveButton;

	@FXML
	private Button generateButton;

	@FXML
	private Button deleteButton;

	@FXML
	private Button copyButton;

	@FXML
	private Button includeButton;

	@FXML
	private Button excludeButton;

	@FXML
	private CheckBox isGeneratedCheckBox;

	@FXML
	private ComboBox<String> algorithmComboBox;

	@FXML
	private ComboBox<String> interpolatorComboBox;

	@FXML
	private ComboBox<String> instanceComboBox;

	@FXML
	private DatePicker quoteDate;

	@FXML
	private Button addDelta;

	@FXML
	private Button removeDelta;

	@FXML
	private ListView<String> selectedDeltas;

	@FXML
	private TextField deltaToAdd;

	private FXVolatilitySurfaceBusinessDelegate fxVolatilitySurfaceBusinessDelegate;

	private TextField optionExpiryTextField = new TextField();

	private TextField deltaTextField = new TextField();

	private TextField volatilityTextField = new TextField();

	private FXVolatilitySurface surface;

	// This method is called by the FXMLLoader when initialization is complete
	public void initialize() {
		super.initialize();

		saveButton.setDisable(true);
		copyButton.setDisable(true);
		deleteButton.setDisable(true);
		fxVolatilitySurfaceBusinessDelegate = new FXVolatilitySurfaceBusinessDelegate();

		pointsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

		pointOptionExpiry.setCellValueFactory(cellData -> cellData.getValue().xAxisProperty());

		pointDelta.setCellValueFactory(cellData -> cellData.getValue().yAxisProperty());

		pointVolatility.setCellFactory(_ -> new TradistaEditingCell<>());

		pointVolatility.setOnEditCommit(t -> {
			try {
				TradistaGUIUtil.parseAmount(t.getNewValue(), VOLATILITY);
				t.getTableView().getItems().get(t.getTablePosition().getRow()).setZAxis(t.getNewValue());
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
			pointsTable.refresh();
		});

		pointVolatility.setCellValueFactory(cellData -> cellData.getValue().zAxisProperty());

		VBox optionExpiryGraphic = new VBox();
		Label optionExpiryLabel = new Label("Option Expiry");
		optionExpiryLabel.setMaxWidth(100);
		optionExpiryGraphic.setAlignment(Pos.CENTER);
		optionExpiryGraphic.getChildren().addAll(optionExpiryLabel, optionExpiryTextField);
		pointOptionExpiry.setGraphic(optionExpiryGraphic);

		VBox deltaGraphic = new VBox();
		Label deltaLabel = new Label(DELTA);
		deltaLabel.setMaxWidth(100);
		deltaGraphic.setAlignment(Pos.CENTER);
		deltaGraphic.getChildren().addAll(deltaLabel, deltaTextField);
		pointDelta.setGraphic(deltaGraphic);

		VBox volatilityGraphic = new VBox();
		Label volatilityLabel = new Label(VOLATILITY);
		volatilityLabel.setMaxWidth(100);
		volatilityGraphic.setAlignment(Pos.CENTER);
		volatilityGraphic.getChildren().addAll(volatilityLabel, volatilityTextField);
		pointVolatility.setGraphic(volatilityGraphic);

		optionExpiryTextField.setMaxWidth(100);
		deltaTextField.setMaxWidth(100);
		volatilityTextField.setMaxWidth(100);

		volatilitySurface.valueProperty().addListener((_, _, surf) -> {
			if (surf != null) {
				surface = surf;
				isGeneratedCheckBox.setSelected(surf.isGenerated());
				interpolatorComboBox.setValue(surf.getInterpolator());
				algorithmComboBox.setValue(surf.getAlgorithm());
				instanceComboBox.setValue(surf.getInstance());
				saveButton.setDisable(false);
				copyButton.setDisable(false);
				deleteButton.setDisable(false);
				selectedDeltas
						.setItems(FXCollections.observableArrayList(TradistaGUIUtil.formatAmounts(surf.getDeltas())));

				List<SurfacePointProperty> properties = null;
				try {
					properties = buildTableContent(surf.getPoints());
				} catch (TradistaBusinessException | TradistaTechnicalException te) {
					TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
					alert.showAndWait();
				}

				// 1. Wrap the ObservableList in a FilteredList
				// (initially display all
				// data).
				FilteredList<SurfacePointProperty> filteredData = new FilteredList<>(
						FXCollections.observableArrayList(properties));

				// 3. Wrap the FilteredList in a SortedList.
				SortedList<SurfacePointProperty> sortedData = new SortedList<>(filteredData);

				// 4. Bind the SortedList comparator to the
				// TableView
				// comparator.
				sortedData.comparatorProperty().bind(pointsTable.comparatorProperty());

				// 2. Set the filter Predicate whenever the filter
				// changes.
				optionExpiryTextField.textProperty()
						.addListener((_, _, newValue) -> filteredData.setPredicate(point -> {
							// If filter text is
							// empty,
							// display all
							// option expiries.
							if (newValue == null || newValue.isEmpty()) {
								return true;
							}
							return point.getXAxis().toUpperCase().contains(newValue.toUpperCase());
						}));

				deltaTextField.textProperty().addListener((_, _, newValue) -> filteredData.setPredicate(point -> {
					// If filter text is
					// empty,
					// display all
					// option expiries.
					if (newValue == null || newValue.isEmpty()) {
						return true;
					}
					return point.getYAxis().toUpperCase().contains(newValue.toUpperCase());
				}));

				volatilityTextField.textProperty().addListener((_, _, newValue) -> filteredData.setPredicate(point -> {
					// If filter text is empty, display
					// all
					// option expiries.
					if (newValue == null || newValue.isEmpty()) {
						return true;
					}
					return point.getZAxis().contains(newValue);
				}));

				pointsTable.setItems(sortedData);
				pointsTable.refresh();

				quoteDate.setValue(surf.getQuoteDate());
				quotesList.getItems().clear();
				if (surf.getQuotes() != null) {
					selectedQuotesList.setItems(FXCollections.observableArrayList(surf.getQuotes()));
				}
				quoteSet.setValue(surf.getQuoteSet());

			} else {
				surface = null;
				algorithmComboBox.getSelectionModel().clearSelection();
				interpolatorComboBox.getSelectionModel().clearSelection();
				instanceComboBox.getSelectionModel().clearSelection();
				selectedQuotesList.getItems().clear();
				quoteDate.setValue(null);
				selectedDeltas.getItems().clear();
				pointsTable.setItems(null);
			}
		});

		TradistaGUIUtil.fillComboBox(fxVolatilitySurfaceBusinessDelegate.getAllGenerationAlgorithms(),
				algorithmComboBox);
		TradistaGUIUtil.fillComboBox(fxVolatilitySurfaceBusinessDelegate.getAllInterpolators(), interpolatorComboBox);
		TradistaGUIUtil.fillComboBox(fxVolatilitySurfaceBusinessDelegate.getAllInstances(), instanceComboBox);
		TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);

	}

	@Override
	@FXML
	public void refresh() {
		super.refresh();
		TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);
	}

	private void buildSurface(FXVolatilitySurface surface) throws TradistaBusinessException {
		if (surface == null) {
			String name = null;
			if (volatilitySurface.getValue() != null) {
				name = this.volatilitySurface.getValue().getName();
			}
			surface = new FXVolatilitySurface(name, ClientUtil.getCurrentUser().getProcessingOrg());
		}
		surface.setQuotes(new ArrayList<>(selectedQuotesList.getItems()));

		List<SurfacePoint<Integer, BigDecimal, BigDecimal>> surfacePoints = toSurfacePointList(pointsTable.getItems());
		surface.setPoints(surfacePoints);

		surface.setQuoteSet(quoteSet.getValue());

		List<BigDecimal> deltas = TradistaGUIUtil.parseAmounts(selectedDeltas.getItems(), DELTA);
		surface.setDeltas(deltas);
		if (isGeneratedCheckBox.isSelected()) {
			surface.setInstance(instanceComboBox.getValue());
			surface.setInterpolator(interpolatorComboBox.getValue());
			surface.setAlgorithm(algorithmComboBox.getValue());
		}
		surface.setQuoteDate(quoteDate.getValue());
	}

	@FXML
	protected void save() {
		try {
			if (surface == null) {
				throw new TradistaBusinessException("The surface must be loaded.");
			}

			boolean isNew = (surface.getId() == 0);
			LegalEntity po = null;
			boolean proceed = false;

			if (ClientUtil.isCurrentUserAdmin() && isNew) {
				TradistaSaveConfirmationDialog dialog = new TradistaSaveConfirmationDialog("FX Volatility Surface",
						ClientUtil.getCurrentProcessingOrg(), false);
				Optional<LegalEntity> result = dialog.showAndWait();
				if (result.isPresent()) {
					po = result.get();
					proceed = true;
				}
			} else {
				TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
				confirmation.setTitle("Save FX Volatility Surface");
				confirmation.setHeaderText("Save FX Volatility Surface");
				confirmation.setContentText("Do you want to save this FX Volatility Surface?");

				Optional<ButtonType> result = confirmation.showAndWait();
				if (result.isPresent() && result.get() == ButtonType.OK) {
					proceed = true;
					po = surface.getProcessingOrg();
				}
			}

			if (proceed) {
				if (isNew) {
					surface = new FXVolatilitySurface(surface.getName(), po);
				}
				buildSurface(surface);
				surface.setId(fxVolatilitySurfaceBusinessDelegate.saveFXVolatilitySurface(surface));
				TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void copy() {
		try {
			String copyName = null;
			LegalEntity po = null;
			boolean proceed = false;

			if (ClientUtil.isCurrentUserAdmin()) {
				TradistaCopyDialog dialog = new TradistaCopyDialog("FX Volatility Surface", surface.getProcessingOrg(),
						surface.getName(), false);
				Optional<TradistaCopyDialog.Result> result = dialog.showAndWait();
				if (result.isPresent()) {
					copyName = result.get().getName();
					po = result.get().getProcessingOrg();
					proceed = true;
				}
			} else {
				TradistaTextInputDialog dialog = new TradistaTextInputDialog();
				dialog.setTitle("Surface name");
				dialog.setHeaderText("Surface name selection");
				dialog.setContentText("Please choose a Surface name:");

				Optional<String> result = dialog.showAndWait();
				if (result.isPresent()) {
					copyName = result.get();
					po = ClientUtil.getCurrentUser().getProcessingOrg();
					proceed = true;
				}
			}

			if (proceed) {
				FXVolatilitySurface copyFXVolatilitySurface = new FXVolatilitySurface(copyName, po);
				buildSurface(copyFXVolatilitySurface);
				copyFXVolatilitySurface
						.setId(fxVolatilitySurfaceBusinessDelegate.saveFXVolatilitySurface(copyFXVolatilitySurface));
				surface = copyFXVolatilitySurface;
				TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void delete() {
		try {
			if (TradistaAlert.showConfirmationDialog("Delete FX Volatility Surface",
					"Do you want to delete this FX Volatility Surface?")) {
				fxVolatilitySurfaceBusinessDelegate.deleteFXVolatilitySurface(surface.getId());
				surface = null;
				TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);
			}

		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void include() {
		selectedQuotesList.getItems().addAll(quotesList.getSelectionModel().getSelectedItems());
		quotesList.getItems().removeAll(quotesList.getSelectionModel().getSelectedItems());
	}

	@FXML
	protected void exclude() {
		quotesList.getItems().addAll(selectedQuotesList.getSelectionModel().getSelectedItems());
		selectedQuotesList.getItems().removeAll(selectedQuotesList.getSelectionModel().getSelectedItems());
	}

	@FXML
	protected void search() {
		String search = quoteNameTextField.getText();
		if (quoteNameTextField.getText() != null) {
			search = FXOptionTrade.FX_OPTION + ".%" + search.replace("%", "") + "%";
		}
		fillQuoteNames(search);
	}

	@FXML
	protected void addDelta() {
		try {
			BigDecimal delta = TradistaGUIUtil.parseAmount(deltaToAdd.getText(), DELTA);
			if (delta == null) {
				throw new TradistaBusinessException(String.format("The %s is mandatory.", DELTA));
			}
			boolean deltaExists = false;
			if (selectedDeltas.getItems() != null && !selectedDeltas.getItems().isEmpty()) {
				for (BigDecimal d : TradistaGUIUtil.parseAmounts(selectedDeltas.getItems(), DELTA)) {
					if (d.compareTo(delta) == 0) {
						deltaExists = true;
						break;
					}
				}
			}
			if (!deltaExists) {
				selectedDeltas.getItems().add(deltaToAdd.getText());
				List<SurfacePoint<Integer, BigDecimal, BigDecimal>> points = toSurfacePointList(pointsTable.getItems());
				List<SurfacePointProperty> properties = buildTableContent(points);
				pointsTable.setItems(FXCollections.observableArrayList(properties));
				pointsTable.refresh();
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void removeDelta() {
		String deltaToBeRemoved = selectedDeltas.getSelectionModel().getSelectedItem();
		if (deltaToBeRemoved == null) {
			return;
		}
		try {
			if (pointsTable.getItems() != null && !pointsTable.getItems().isEmpty()) {
				for (SurfacePointProperty prop : pointsTable.getItems()) {
					if (TradistaGUIUtil.parseAmount(prop.getYAxis(), DELTA)
							.compareTo(TradistaGUIUtil.parseAmount(deltaToBeRemoved, DELTA)) == 0) {
						if (!StringUtils.isEmpty(prop.getZAxis())) {
							if (TradistaAlert.showConfirmationDialog("Remove Delta",
									"Some volatilities exist for this delta. Do you really want to remove it?")) {
								selectedDeltas.getItems().remove(deltaToBeRemoved);
								List<SurfacePoint<Integer, BigDecimal, BigDecimal>> points = toSurfacePointList(
										pointsTable.getItems());
								List<SurfacePoint<Integer, BigDecimal, BigDecimal>> toBeRemoved = new ArrayList<>();
								if (!points.isEmpty()) {
									for (SurfacePoint<Integer, BigDecimal, BigDecimal> p : points) {
										if (p.getyAxis()
												.compareTo(TradistaGUIUtil.parseAmount(deltaToBeRemoved, DELTA)) == 0) {
											toBeRemoved.add(p);
										}
									}
								}
								points.removeAll(toBeRemoved);
								List<SurfacePointProperty> properties = buildTableContent(points);
								pointsTable.setItems(FXCollections.observableArrayList(properties));
								pointsTable.refresh();
							}
							return;
						}
					}
				}
			}
			selectedDeltas.getItems().remove(deltaToBeRemoved);
			List<SurfacePoint<Integer, BigDecimal, BigDecimal>> points = toSurfacePointList(pointsTable.getItems());
			List<SurfacePoint<Integer, BigDecimal, BigDecimal>> toBeRemoved = new ArrayList<>();
			if (!points.isEmpty()) {
				for (SurfacePoint<Integer, BigDecimal, BigDecimal> p : points) {
					if (p.getyAxis().compareTo(TradistaGUIUtil.parseAmount(deltaToBeRemoved, DELTA)) == 0) {
						toBeRemoved.add(p);
					}
				}
			}
			points.removeAll(toBeRemoved);
			List<SurfacePointProperty> properties = buildTableContent(points);
			pointsTable.setItems(FXCollections.observableArrayList(properties));
			pointsTable.refresh();
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void generate() {
		List<String> quoteNames = toQuoteStringList(selectedQuotesList.getItems());
		try {
			List<BigDecimal> deltas = TradistaGUIUtil.parseAmounts(selectedDeltas.getItems(), DELTA);
			List<SurfacePoint<Integer, BigDecimal, BigDecimal>> surfacePoints;
			surfacePoints = fxVolatilitySurfaceBusinessDelegate.generate(algorithmComboBox.getValue(),
					interpolatorComboBox.getValue(), instanceComboBox.getValue(), quoteDate.getValue(),
					quoteSet.getValue(), quoteNames, deltas);
			// Update the points table
			pointsTable.setItems(FXCollections.observableArrayList(toSurfacePointPropertyList(surfacePoints)));
			pointsTable.refresh();

		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void create() {
		try {
			FXVolatilitySurfaceCreatorDialog dialog = new FXVolatilitySurfaceCreatorDialog();
			Optional<FXVolatilitySurface> result = dialog.showAndWait();

			if (result.isPresent()) {
				FXVolatilitySurface surface = result.get();
				fxVolatilitySurfaceBusinessDelegate.saveFXVolatilitySurface(surface);
				TradistaFXGUIUtil.fillFXVolatilitySurfaceComboBox(volatilitySurface);
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	public static List<BigDecimal> toDeltaList(ObservableList<DeltaProperty> items) throws TradistaBusinessException {
		List<BigDecimal> deltaList = new ArrayList<>();
		for (DeltaProperty delta : items) {
			deltaList.add(TradistaGUIUtil.parseAmount(delta.getValue().getValue(), DELTA));
		}

		return deltaList;
	}

	private List<SurfacePointProperty> buildTableContent(List<SurfacePoint<Integer, BigDecimal, BigDecimal>> data)
			throws TradistaBusinessException {
		if (data != null) {
			Collection<Number> optionExpiries = fxVolatilitySurfaceBusinessDelegate.getAllOptionExpiries();
			List<BigDecimal> deltas = TradistaGUIUtil.parseAmounts(selectedDeltas.getItems(), DELTA);

			for (Number optionExpiry : optionExpiries) {
				for (BigDecimal delta : deltas) {
					SurfacePoint<Integer, BigDecimal, BigDecimal> point = new SurfacePoint<>((Integer) optionExpiry,
							delta, null);
					if (!data.contains(point)) {
						data.add(point);
					}
				}
			}

			Collections.sort(data);

			return FXCollections.observableArrayList(toSurfacePointPropertyList(data));
		} else
			return FXCollections.emptyObservableList();
	}

	private List<SurfacePointProperty> toSurfacePointPropertyList(
			List<SurfacePoint<Integer, BigDecimal, BigDecimal>> data) {
		List<SurfacePointProperty> surfacePointPropertyList = new ArrayList<>();
		for (SurfacePoint<Integer, BigDecimal, BigDecimal> point : data) {
			String optionExpiry = toPeriodString(point.getxAxis());
			String delta = TradistaGUIUtil.formatAmount(point.getyAxis());
			String volatility = point.getzAxis() == null ? StringUtils.EMPTY
					: TradistaGUIUtil.formatAmount(point.getzAxis());
			if (!optionExpiry.isEmpty()) {
				surfacePointPropertyList.add(new SurfacePointProperty(optionExpiry, delta, volatility));
			}
		}

		return surfacePointPropertyList;
	}

	private List<SurfacePoint<Integer, BigDecimal, BigDecimal>> toSurfacePointList(List<SurfacePointProperty> data)
			throws TradistaBusinessException {
		List<SurfacePoint<Integer, BigDecimal, BigDecimal>> surfacePointList = new ArrayList<>();
		if (data != null && !data.isEmpty()) {
			for (SurfacePointProperty point : data) {
				try {
					String optionExpiry = point.getXAxis();
					if (!optionExpiry.isEmpty()) {
						String volatility = point.getZAxis();
						if (volatility != null && !volatility.isEmpty()) {
							surfacePointList.add(new SurfacePoint<>(
									fxVolatilitySurfaceBusinessDelegate.getOptionExpiryValue(optionExpiry),
									TradistaGUIUtil.parseAmount(point.getYAxis(), DELTA),
									TradistaGUIUtil.parseAmount(point.getZAxis(), VOLATILITY)));
						}
					}
				} catch (DateTimeParseException dtpe) {
					logger.error(dtpe.getMessage(), dtpe);
				}
			}
		}

		return surfacePointList;
	}

	private String toPeriodString(Number period) {
		String p = StringUtils.EMPTY;
		if (period.longValue() == (30)) {
			p = "1M";
		}
		if (period.longValue() == (91)) {
			p = "3M";
		}
		if (period.longValue() == (183)) {
			p = "6M";
		}
		if (period.longValue() == 365) {
			p = "1Y";
		}
		if (period.longValue() == 700) {
			p = "2Y";
		}
		if (period.longValue() == 1065) {
			p = "3Y";
		}
		if (period.longValue() == 1400) {
			p = "4Y";
		}
		if (period.longValue() == 1765) {
			p = "5Y";
		}
		if (period.longValue() == 2465) {
			p = "7Y";
		}
		if (period.longValue() == 3650) {
			p = "10Y";
		}

		return p;
	}

	private List<String> toQuoteStringList(List<Quote> data) {
		List<String> nameList = new ArrayList<>();
		for (Quote quote : data) {
			nameList.add(quote.getName());
		}

		return nameList;
	}

	public static class QuoteProperty {

		private final SimpleLongProperty id;
		private final SimpleStringProperty name;

		private QuoteProperty(String name, long id) {
			this.name = new SimpleStringProperty(name);
			this.id = new SimpleLongProperty(id);
		}

		public String getName() {
			return name.get();
		}

		public void setName(String name) {
			this.name.set(name);
		}

		public long getId() {
			return id.get();
		}

		public void setId(long id) {
			this.id.set(id);
		}

		public boolean equals(Object o) {
			if (o == this) {
				return true;
			}
			if (!(o instanceof QuoteProperty)) {
				return false;
			}

			return name.get().equals(((QuoteProperty) o).getName());
		}

		public int hashCode() {
			return name.hashCode();
		}
	}

	public static class DeltaProperty {

		private final StringProperty value;

		public DeltaProperty(String value) {
			this.value = new SimpleStringProperty(value);
		}

		public StringProperty getValue() {
			return value;
		}

		public void setValue(String name) {
			this.value.set(name);
		}

		public boolean equals(Object o) {
			if (o == this) {
				return true;
			}
			if (!(o instanceof DeltaProperty)) {
				return false;
			}

			return (getValue().getValue().compareTo(((DeltaProperty) o).getValue().getValue()) == 0);
		}

		public int hashCode() {
			return value.hashCode();
		}
	}

}