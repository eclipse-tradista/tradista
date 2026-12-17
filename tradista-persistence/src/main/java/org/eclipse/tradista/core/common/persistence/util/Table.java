package org.eclipse.tradista.core.common.persistence.util;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/********************************************************************************
 * Copyright (c) 2025 Olivier Asuncion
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

public final class Table {

	private final String name;

	private final String id;

	private final String alias;

	private final Field[] fields;

	public Table(String name, Field[] fields) {
		this(name, fields, null);
	}

	private Table(String name, Field[] fields, String alias) {
		StringBuilder errMsg = new StringBuilder();
		if (StringUtils.isBlank(name)) {
			errMsg.append(String.format("the table name is mandatory.%n"));
		}
		// When #Table(String, String) will be removed, a check on fields should be
		// added here.
		if (!errMsg.isEmpty()) {
			throw new IllegalArgumentException(errMsg.toString());
		}
		if (fields != null) {
			for (Field f : fields) {
				f.setTable(this);
			}
		}
		this.name = name;
		this.fields = fields;
		this.id = null;
		this.alias = StringUtils.isBlank(alias) ? null : alias;
	}

	public static Table aliased(String name, String alias, Field... fields) {
		if (StringUtils.isBlank(alias)) {
			throw new IllegalArgumentException("the table alias is mandatory.");
		}
		return new Table(name, fields, alias);
	}

	/**
	 * @deprecated Use {@link #Table(String, Field[])} instead
	 * @param name   the table name
	 * @param id     the table id
	 * @param fields the table fields
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public Table(String name, String id, Field[] fields) {
		StringBuilder errMsg = new StringBuilder();
		if (StringUtils.isBlank(name)) {
			errMsg.append(String.format("the table name is mandatory.%n"));
		}
		if (StringUtils.isBlank(id)) {
			errMsg.append("the table id is mandatory.");
		}
		// When #Table(String, String) will be removed, a check on fields should be
		// added here.
		if (!errMsg.isEmpty()) {
			throw new IllegalArgumentException(errMsg.toString());
		}
		if (fields != null) {
			for (Field f : fields) {
				f.setTable(this);
			}
		}
		this.name = name;
		this.id = id;
		this.fields = fields;
		this.alias = null;
	}

	/**
	 * @deprecated Use {@link #Table(String, Field[])} instead
	 * @param name the table name
	 * @param id   the table id
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public Table(String name, String id) {
		this(name, id, null);
	}

	public Field[] getFields() {
		return fields.clone();
	}

	/**
	 * @deprecated table ids won't be used anymore
	 * @return the table id field
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public String id() {
		return id;
	}

	/**
	 * @deprecated use {@link #getName()} instead
	 * @return the table name
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public String name() {
		return name;
	}

	public String getAlias() {
		return alias;
	}

	public String getName() {
		return name;
	}

	/**
	 * Returns the SQL reference to use for qualifying fields (the alias if defined,
	 * otherwise the table name).
	 */
	public String getReference() {
		return alias != null ? alias : name;
	}

	/**
	 * Returns the SQL table declaration for FROM / JOIN clauses (including alias if
	 * defined).
	 */
	public String getDeclaration() {
		return alias != null ? name + StringUtils.SPACE + alias : name;
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, alias);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Table other = (Table) obj;
		return Objects.equals(name, other.name) && Objects.equals(alias, other.alias);
	}

	@Override
	public String toString() {
		return name;
	}
}