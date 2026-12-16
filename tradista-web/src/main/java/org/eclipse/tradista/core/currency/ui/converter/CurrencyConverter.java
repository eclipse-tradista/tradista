package org.eclipse.tradista.core.currency.ui.converter;

import java.io.Serializable;

import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.service.CurrencyBusinessDelegate;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.inject.Inject;

/********************************************************************************
 * Copyright (c) 2022 Olivier Asuncion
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

@ApplicationScoped
@FacesConverter(value = "currencyConverter", managed = true)
public class CurrencyConverter implements Serializable, Converter<Currency> {

	private static final long serialVersionUID = 3802860683043711768L;

	@Inject
	private CurrencyBusinessDelegate currencyBusinessDelegate;

	@Override
	public String getAsString(FacesContext context, UIComponent component, Currency currency) {
		return currency.toString();
	}

	@Override
	public Currency getAsObject(FacesContext context, UIComponent component, String value) {
		Currency currency = null;
		try {
			currency = currencyBusinessDelegate.getCurrencyByIsoCode(value);
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			throw new ConverterException(String.format("Could not convert currency %s", value), te);
		}
		return currency;
	}

}