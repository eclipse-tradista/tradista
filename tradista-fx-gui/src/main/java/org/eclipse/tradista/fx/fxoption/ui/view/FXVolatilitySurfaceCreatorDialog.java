package org.eclipse.tradista.fx.fxoption.ui.view;

import static org.eclipse.tradista.fx.fxoption.ui.util.FXOptionUIConstants.DELTA;

import java.math.BigDecimal;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.util.TradistaGUIUtil;
import org.eclipse.tradista.core.common.ui.view.TradistaAlert;
import org.eclipse.tradista.core.common.ui.view.TradistaDialog;
import org.eclipse.tradista.core.common.util.ClientUtil;
import org.eclipse.tradista.core.legalentity.model.BlankLegalEntity;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.fx.fxoption.model.FXVolatilitySurface;
import org.eclipse.tradista.fx.fxoption.ui.controller.FXVolatilitySurfacesController;
import org.eclipse.tradista.fx.fxoption.ui.controller.FXVolatilitySurfacesController.DeltaProperty;

import javafx.geometry.Insets;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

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

public class FXVolatilitySurfaceCreatorDialog extends TradistaDialog<FXVolatilitySurface> {

	public FXVolatilitySurfaceCreatorDialog() {
		super();
		String entityName = "FX Volatility Surface";
		setTitle(String.format("%s Creation", entityName));
		Label nameLabel = new Label("Name: ");
		TextField nameTextField = new TextField();
		Label addDeltaLabel = new Label("Add a delta: ");
		TextField addDeltaTextField = new TextField();
		TableView<DeltaProperty> selectedDeltas = new TableView<>();
		TableColumn<DeltaProperty, String> deltaValue = new TableColumn<>();
		selectedDeltas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		deltaValue.setText(DELTA);
		selectedDeltas.getColumns().add(deltaValue);
		deltaValue.setCellValueFactory(cellData -> cellData.getValue().getValue());

		Label poLabel = new Label("Processing Org: ");
		ComboBox<LegalEntity> poComboBox = new ComboBox<>();
		boolean isAdmin = ClientUtil.isCurrentUserAdmin();
		if (isAdmin) {
			TradistaGUIUtil.fillProcessingOrgComboBox(poComboBox);
			poComboBox.getItems().add(0, BlankLegalEntity.getInstance());
			poComboBox.getSelectionModel().selectFirst();
		} else {
			poComboBox.setValue(ClientUtil.getCurrentUser().getProcessingOrg());
		}

		GridPane grid = new GridPane();
		grid.setStyle("-fx-padding: 20; -fx-hgap: 20; -fx-vgap: 20;");

		HBox headerHBox = new HBox();
		Label label1 = new Label();
		Label label2 = new Label();
		label2.getStyleClass().add("labelBold");
		Label label3 = new Label();
		headerHBox.getChildren().addAll(label1, label2, label3);

		grid.add(headerHBox, 1, 1, 2, 1);
		GridPane.setMargin(headerHBox, new Insets(0, 0, 20, 0));

		updateHeader(entityName, poComboBox.getValue(), label1, label2, label3);

		poComboBox.valueProperty().addListener((_, _, newValue) -> {
			updateHeader(entityName, newValue, label1, label2, label3);
			if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
				getDialogPane().getScene().getWindow().sizeToScene();
			}
		});

		grid.add(nameLabel, 1, 2);
		grid.add(nameTextField, 2, 2);
		grid.add(addDeltaLabel, 1, 3);
		grid.add(addDeltaTextField, 2, 3);
		grid.add(selectedDeltas, 1, 4);

		if (isAdmin) {
			grid.add(poLabel, 1, 5);
			grid.add(poComboBox, 2, 5);
		}

		GridPane buttonsGrid = new GridPane();
		Button add = new Button("Add");
		Button delete = new Button("Delete");
		buttonsGrid.add(add, 1, 1);
		buttonsGrid.add(delete, 1, 2);
		buttonsGrid.setStyle("-fx-vgap: 20;");
		grid.add(buttonsGrid, 2, 4);
		getDialogPane().setContent(grid);
		getDialogPane().setMinWidth(500);

		delete.setOnAction(_ -> selectedDeltas.getItems().remove(selectedDeltas.getSelectionModel().getSelectedItem()));

		add.setOnAction(_ -> {
			try {
				if (!StringUtils.isBlank(addDeltaTextField.getText())) {
					BigDecimal delta = TradistaGUIUtil.parseAmount(addDeltaTextField.getText(), DELTA);
					boolean deltaExists = false;
					if (selectedDeltas.getItems() != null && !selectedDeltas.getItems().isEmpty()) {
						for (DeltaProperty prop : selectedDeltas.getItems()) {
							if (TradistaGUIUtil.parseAmount(prop.getValue().getValue(), DELTA).compareTo(delta) == 0) {
								deltaExists = true;
								break;
							}
						}
					}
					if (!deltaExists) {
						selectedDeltas.getItems().add(new DeltaProperty(addDeltaTextField.getText()));
					}
				}
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
		});

		ButtonType buttonTypeOk = new ButtonType("Create", ButtonData.OK_DONE);
		ButtonType buttonTypeCancel = new ButtonType("Cancel", ButtonData.CANCEL_CLOSE);

		getDialogPane().getButtonTypes().add(buttonTypeOk);
		getDialogPane().getButtonTypes().add(buttonTypeCancel);
		setResultConverter(b -> {
			if (b == buttonTypeOk) {
				try {
					LegalEntity po = (poComboBox.getValue() instanceof BlankLegalEntity) ? null : poComboBox.getValue();
					FXVolatilitySurface surface = new FXVolatilitySurface(nameTextField.getText(), po);
					surface.setDeltas(FXVolatilitySurfacesController.toDeltaList(selectedDeltas.getItems()));
					return surface;
				} catch (TradistaBusinessException | TradistaTechnicalException te) {
					TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
					alert.showAndWait();
				}
			}
			return null;
		});
		TradistaGUIUtil.resizeComponents(getDialogPane().getScene().getWindow());
	}

	private void updateHeader(String entityName, LegalEntity po, Label label1, Label label2, Label label3) {
		if (po == null || po instanceof BlankLegalEntity) {
			label1.setText(String.format("The new %s will be global.", entityName));
			label2.setText(StringUtils.EMPTY);
			label3.setText(StringUtils.EMPTY);
		} else {
			label1.setText(String.format("The new %s will be linked to Processing Org ", entityName));
			label2.setText(po.getShortName());
			label3.setText(".");
		}
	}

}