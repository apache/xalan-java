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
package org.apache.xalan.tests.util;

import java.io.IOException;
import java.io.InputStream;

import org.xml.sax.EntityResolver;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * Class definition, representing java Xalan-J XSL 3 
 * XML parse entity resolver.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XalanJXmlEntityResolver implements EntityResolver {
	
	private static final String XHTML_ENTITY_DTD_FILE_NAME = "xhtml_entities.dtd";	

	@Override
	public InputSource resolveEntity(String publicId, String systemId) throws SAXException, IOException {

		InputStream inpStream = getClass().getResourceAsStream("/" + XHTML_ENTITY_DTD_FILE_NAME);
        
		if (inpStream != null) {
            return new InputSource(inpStream);
        }
        
        return null;
	}

}
