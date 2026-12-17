package org.eclipse.tradista.core.configuration.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.configuration.model.UIConfiguration;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.user.model.User;
import org.eclipse.tradista.core.user.persistence.UserSQL;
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

class UIConfigurationSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "USER.sql", "UI_CONFIGURATION.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private User user;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM UI_CONFIGURATION",
				"DELETE FROM TRADISTA_USER", "DELETE FROM LEGAL_ENTITY");
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		user = new User("John", "Doe", po);
		user.setLogin("jdoe");
		user.setPassword("secret");
		UserSQL.saveUser(user);
	}

	private UIConfiguration createConfig(String style) {
		UIConfiguration config = new UIConfiguration(user);
		DecimalFormat df = new DecimalFormat();
		DecimalFormatSymbols dfs = new DecimalFormatSymbols();
		dfs.setDecimalSeparator('.');
		dfs.setGroupingSeparator(',');
		df.setDecimalFormatSymbols(dfs);
		df.setMaximumFractionDigits(2);
		df.setRoundingMode(RoundingMode.HALF_UP);
		config.setDecimalFormat(df);
		config.setStyle(style);
		return config;
	}

	@Test
	void testSaveAndGetUIConfiguration() {
		UIConfigurationSQL.saveUIConfiguration(createConfig("Default"));

		UIConfiguration loaded = UIConfigurationSQL.getUIConfiguration(user);
		assertNotNull(loaded);
		assertEquals("Default", loaded.getStyle());
		assertEquals('.', loaded.getDecimalFormat().getDecimalFormatSymbols().getDecimalSeparator());
		assertEquals(RoundingMode.HALF_UP, loaded.getDecimalFormat().getRoundingMode());
	}

	@Test
	void testUpdateUIConfiguration() {
		UIConfiguration config = createConfig("Default");
		UIConfigurationSQL.saveUIConfiguration(config);

		config.setStyle("Dark");
		UIConfigurationSQL.saveUIConfiguration(config);
		assertEquals("Dark", UIConfigurationSQL.getUIConfiguration(user).getStyle());
	}

}