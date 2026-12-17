package org.eclipse.tradista.core.inventory.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.exchange.model.Exchange;
import org.eclipse.tradista.core.inventory.model.ProductInventory;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.product.model.Product;
import org.eclipse.tradista.core.product.persistence.ProductSQL;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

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

class ProductInventorySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "BOOK.sql",
			"CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "EXCHANGE.sql", "PRODUCT.sql", "PRODUCT_INVENTORY.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConstruction(
						ConfigurationBusinessDelegate.class, (mock, context) -> {
							when(mock.getScale()).thenReturn((short) 2);
							when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
						});
				return () -> {
					mockedConfig.close();
					mocked.close();
				};
			});

	@Test
	void testProductInventoryCRUDAndQueries() throws Exception {
		LegalEntity po = new LegalEntity("PO_PROD");
		po.setLongName("PO Prod");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		Book book = new Book("PROD_BOOK", po);
		long bookId = BookSQL.saveBook(book);

		long productId;
		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement(
						"INSERT INTO PRODUCT (CREATION_TIME, LAST_UPDATE_TIME) VALUES (CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.executeUpdate();
			try (ResultSet rs = stmt.getGeneratedKeys()) {
				rs.next();
				productId = rs.getLong(1);
			}
		}

		Product product = new Product((Exchange) null) {
			private static final long serialVersionUID = 1L;

			@Override
			public String getProductType() {
				return "TestProduct";
			}
		};
		product.setId(productId);

		try (MockedStatic<ProductSQL> mockedProductSql = mockStatic(ProductSQL.class)) {
			mockedProductSql.when(() -> ProductSQL.getProductById(productId)).thenReturn(product);

			LocalDate d1 = LocalDate.of(2026, 6, 1);
			LocalDate d2 = LocalDate.of(2026, 6, 10);

			ProductInventory inv1 = new ProductInventory(book, d1, product);
			inv1.setTo(d2.minusDays(1));
			inv1.setQuantity(new BigDecimal("100.00"));
			inv1.setAveragePrice(new BigDecimal("99.505"));

			ProductInventory inv2 = new ProductInventory(book, d2, product);
			inv2.setQuantity(new BigDecimal("150.00"));
			inv2.setAveragePrice(new BigDecimal("101.25"));

			ProductInventorySQL.save(Set.of(inv1, inv2));

			Set<ProductInventory> all = ProductInventorySQL.getProductInventoriesByProductAndBookIds(productId, bookId);
			assertNotNull(all);
			assertEquals(2, all.size());

			Set<ProductInventory> open = ProductInventorySQL
					.getOpenPositionsFromProductInventoryByProductAndBookIds(productId, bookId);
			assertEquals(1, open.size());

			ProductInventory before = ProductInventorySQL
					.getLastProductInventoryBeforeDateByProductAndBookIds(productId, bookId, LocalDate.of(2026, 6, 5));
			assertNotNull(before);
			assertEquals(0, new BigDecimal("99.51").compareTo(before.getAveragePrice()));

			ProductInventory after = ProductInventorySQL.getFirstProductInventoryAfterDateByProductAndBookIds(productId,
					bookId, LocalDate.of(2026, 6, 5));
			assertNotNull(after);
			assertEquals(0, new BigDecimal("150.00").compareTo(after.getQuantity()));

			assertEquals(0, new BigDecimal("150.00").compareTo(ProductInventorySQL
					.getQuantityByDateProductAndBookIds(productId, bookId, LocalDate.of(2026, 6, 15))));
			assertEquals(0, new BigDecimal("101.25").compareTo(ProductInventorySQL
					.getAveragePriceByDateProductAndBookIds(productId, bookId, LocalDate.of(2026, 6, 15))));

			Set<ProductInventory> filtered = ProductInventorySQL.getProductInventories(d1, d2, null, productId, bookId,
					false);
			assertEquals(2, filtered.size());

			Set<ProductInventory> beforeList = ProductInventorySQL
					.getProductInventoriesBeforeDateByProductAndBookIds(productId, bookId, d2);
			assertEquals(2, beforeList.size());

			ProductInventorySQL.remove(Set.of(before.getId(), after.getId()));
			assertNull(ProductInventorySQL.getProductInventoriesByProductAndBookIds(productId, bookId));
		}
	}

}