package org.eclipse.tradista.core.common.messaging.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import java.util.Set;

import org.eclipse.tradista.core.common.messaging.model.MessagingEventSubscription;
import org.eclipse.tradista.core.common.messaging.model.MessagingFilter;
import org.eclipse.tradista.core.common.messaging.model.MessagingListener;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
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

class MessagingConfigurationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("MESSAGING_LISTENER.sql",
			"MESSAGING_FILTER.sql", "MESSAGING_LISTENER_FILTER.sql", "MESSAGING_EVENT_SUBSCRIPTION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM MESSAGING_EVENT_SUBSCRIPTION",
				"DELETE FROM MESSAGING_LISTENER_FILTER", "DELETE FROM MESSAGING_LISTENER",
				"DELETE FROM MESSAGING_FILTER");
	}

	@Test
	void testFilterCRUD() {
		MessagingFilter filter = new MessagingFilter("TradeFilter", "org.eclipse.tradista.TestFilter");
		long filterId = MessagingConfigurationSQL.saveFilter(filter);
		assertTrue(filterId > 0);
		assertNotNull(MessagingConfigurationSQL.getFilterById(filterId));
		assertEquals("TradeFilter", MessagingConfigurationSQL.getFilterByName("TradeFilter").getName());
		assertEquals(1, MessagingConfigurationSQL.getAllFilters().size());

		MessagingConfigurationSQL.deleteFilter(filterId);
		assertNull(MessagingConfigurationSQL.getFilterById(filterId));
	}

	@Test
	void testListenerCRUDAndQueries() {
		MessagingFilter filter = new MessagingFilter("TradeFilter", "org.eclipse.tradista.TestFilter");
		MessagingConfigurationSQL.saveFilter(filter);

		MessagingListener listener = new MessagingListener("TradeListener", "queue/trades", 1000L, 10, true);
		listener.setFilters(List.of(filter));
		long listenerId = MessagingConfigurationSQL.saveListener(listener);
		assertTrue(listenerId > 0);

		MessagingListener loaded = MessagingConfigurationSQL.getListenerById(listenerId);
		assertNotNull(loaded);
		assertEquals("TradeListener", loaded.getName());
		assertEquals(1, loaded.getFilters().size());
		assertNotNull(MessagingConfigurationSQL.getListenerByName("TradeListener"));
		assertEquals(1, MessagingConfigurationSQL.getAllListeners().size());
		assertEquals(List.of("TradeListener"), MessagingConfigurationSQL.getAllActiveListenerNames());
		assertEquals(List.of("TradeFilter"),
				MessagingConfigurationSQL.getFilterNamesByListenerQueueName("queue/trades"));

		MessagingConfigurationSQL.deleteListener(listenerId);
		assertNull(MessagingConfigurationSQL.getListenerById(listenerId));
	}

	@Test
	void testSubscriptionsAndQueueRouting() {
		MessagingListener listener = new MessagingListener("TradeListener", "queue/trades", 1000L, 10, true);
		long listenerId = MessagingConfigurationSQL.saveListener(listener);

		MessagingConfigurationSQL.saveSubscriptions("TradeSaved", Set.of(listenerId));
		List<MessagingEventSubscription> subs = MessagingConfigurationSQL.getSubscriptionsByEventType("TradeSaved");
		assertEquals(1, subs.size());
		assertEquals(1, MessagingConfigurationSQL.getAllSubscriptions().size());
		assertEquals(List.of("queue/trades"), MessagingConfigurationSQL.getQueueNamesByEventType("TradeSaved"));
	}

}