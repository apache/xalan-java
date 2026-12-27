/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xalan.processor;

public class XSLAttributeImpl {

	private String m_attrLocalName = null;

	private String m_attrNs = null;

	private String m_attrValue = null;

	/**
	 * Class constructor.
	 */
	public XSLAttributeImpl(String attrLocalName, String attrNs, String attrValue) {
		this.m_attrLocalName = attrLocalName;
		this.m_attrNs = attrNs;
		this.m_attrValue = attrValue;
	}

	public String getAttrLocalName() {
		return m_attrLocalName;
	}

	public void setAttrLocalName(String attrLocalName) {
		this.m_attrLocalName = attrLocalName;
	}

	public String getAttrNs() {
		return m_attrNs;
	}

	public void setAttrNs(String attrNs) {
		this.m_attrNs = attrNs;
	}

	public String getAttrValue() {
		return m_attrValue;
	}

	public void setAttrValue(String attrValue) {
		this.m_attrValue = attrValue;
	}

}
