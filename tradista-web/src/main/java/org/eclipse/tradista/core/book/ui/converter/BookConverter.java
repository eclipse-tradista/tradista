package org.eclipse.tradista.core.book.ui.converter;

import java.io.Serializable;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.service.BookBusinessDelegate;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;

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
@FacesConverter(value = "bookConverter", managed = true)
public class BookConverter implements Serializable, Converter<Book> {

	private static final long serialVersionUID = 3802860683043711768L;

	@Inject
	private BookBusinessDelegate bookBusinessDelegate;

	@Override
	public String getAsString(FacesContext context, UIComponent component, Book book) {
		return book == null ? StringUtils.EMPTY : String.valueOf(book.getId());
	}

	@Override
	public Book getAsObject(FacesContext context, UIComponent component, String value) {
		if (value == null || value.trim().isEmpty()) {
			return null;
		}
		Book book = null;
		try {
			book = bookBusinessDelegate.getBookById(Long.parseLong(value));
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			throw new ConverterException(String.format("Could not convert book %s", value), te);
		} catch (NumberFormatException nfe) {
			throw new ConverterException(String.format("Invalid book identifier %s", value), nfe);
		}
		return book;
	}

}