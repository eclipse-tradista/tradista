package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.FeedConfig;
import org.eclipse.tradista.core.marketdata.model.FeedType;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.QuoteValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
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

class FeedConfigSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "QUOTE.sql", "FEED_CONFIG.sql", "FEED_MAPPING_VALUE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM FEED_MAPPING_VALUE",
				"DELETE FROM FEED_CONFIG", "DELETE FROM QUOTE", "DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_FEED");
		po.setLongName("PO Feed");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);
	}

	private FeedConfig createFeedConfig() {
		Quote quote = new Quote("EUR/USD", QuoteType.EXCHANGE_RATE);
		FeedConfig fc = new FeedConfig("BloombergFeed", po);
		fc.setFeedType(FeedType.BLOOMBERG_BPIPE);
		fc.setMapping(new HashMap<>(Map.of("EURUSD Curncy", quote)));
		fc.setFieldsMapping(new HashMap<>(Map.of("EURUSD Curncy",
				new HashMap<>(Map.of(QuoteValue.BID, "PX_BID", QuoteValue.ASK, "PX_ASK", QuoteValue.OPEN, "PX_OPEN",
						QuoteValue.CLOSE, "PX_CLOSE", QuoteValue.HIGH, "PX_HIGH", QuoteValue.LOW, "PX_LOW",
						QuoteValue.LAST, "PX_LAST")))));
		return fc;
	}

	@Test
	void testSaveAndQueryFeedConfig() {
		long id = FeedConfigSQL.saveFeedConfig(createFeedConfig());
		assertTrue(id > 0);

		FeedConfig byId = FeedConfigSQL.getFeedConfigById(id);
		assertNotNull(byId);
		assertEquals("BloombergFeed", byId.getName());
		assertEquals(1, byId.getMapping().size());

		assertNotNull(FeedConfigSQL.getFeedConfigByNameAndPo("BloombergFeed", po.getId()));
		assertEquals(1, FeedConfigSQL.getFeedConfigsByName("BloombergFeed").size());
		assertEquals(1, FeedConfigSQL.getFeedConfigsByPoId(po.getId()).size());
		assertEquals(1, FeedConfigSQL.getAllFeedConfigs().size());
		assertEquals(Set.of("BloombergFeed"), FeedConfigSQL.getAllFeedConfigNames());
	}

	@Test
	void testDeleteFeedConfig() {
		long id = FeedConfigSQL.saveFeedConfig(createFeedConfig());

		assertTrue(FeedConfigSQL.deleteFeedConfig(id));
		assertNull(FeedConfigSQL.getFeedConfigById(id));
	}

}