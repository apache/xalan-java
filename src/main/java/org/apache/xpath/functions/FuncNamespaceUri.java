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
/*
 * $Id$
 */
package org.apache.xpath.functions;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xml.dtm.DTM;
import org.apache.xpath.XPathContext;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

import xml.xpath31.processor.types.XSAnyURI;
import xml.xpath31.processor.types.XSString;

/**
 * Implementation of XPath 3.1 function fn:namespace-uri.
 * 
 * @xsl.usage advanced
 */
public class FuncNamespaceUri extends FunctionDef1Arg
{

	private static final long serialVersionUID = 6358386272825912243L;

	/**
	 * Class constructor.
	 */
	public FuncNamespaceUri() {
		m_arity = new Short[] { 0, 1 };
	}

	/**
	 * Evaluate the function. The function must return a valid object.
	 * 
	 * @param xctxt                        An XPath context object
	 * @return                             A valid XObject
	 *
	 * @throws javax.xml.transform.TransformerException
	 */
	public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException {

		int context = DTM.NULL;

		SourceLocator srcLocator = xctxt.getSAXLocator();
		
		if (m_arg0 != null) {
			XObject arg0Obj = getFunctionArgEffectiveValue(m_arg0, xctxt);

			if (arg0Obj instanceof XMLNodeCursorImpl) {
				XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)arg0Obj;
				
				context = (xmlNodeCursorImpl.iter()).nextNode();				
			}
			else if (arg0Obj instanceof ResultSequence) {
				ResultSequence rSeq = (ResultSequence)arg0Obj;

				if (rSeq.size() == 0) {
					XSString xsString = new XSString("");

					return xsString; 
				}
				else if (rSeq.size() == 1) {
					arg0Obj = rSeq.item(0);
					
					if (arg0Obj instanceof XMLNodeCursorImpl) {
					   XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)arg0Obj;
					   
					   context = (xmlNodeCursorImpl.iter()).nextNode();
					}
					else {
					   throw new TransformerException("XPTY0004: An XPath function 'namespace-uri' has been supplied with an argument, that is not an xdm node.", srcLocator);
					}
				}
				else {
					throw new TransformerException("XPTY0004: An XPath function 'namespace-uri' has been supplied with an argument, that is not an xdm node.", srcLocator);
				}
			}
		}

		context = getArg0AsNode(xctxt);

		if (context == DTM.NULL) {
			XObject xctxtItem = xctxt.getXPath3ContextItem();

			if (xctxtItem == null) {
				throw new TransformerException("XPDY0002: An XPath function 'namespace-uri' has been called with an absent context item.", srcLocator); 
			}
			else if (!(xctxtItem instanceof XMLNodeCursorImpl)) {
				throw new TransformerException("XPTY0004: An XPath function 'namespace-uri' has been called with a context item, that is not an xdm node.", srcLocator); 
			}
			else {
				XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xctxtItem;

				context = (xmlNodeCursorImpl.iter()).nextNode(); 
			}
		}			 	 

		String str1 = null;

		if (context != DTM.NULL) {
			DTM dtm = xctxt.getDTM(context);
			
			int nodeType = dtm.getNodeType(context);
			
			if (nodeType == DTM.ELEMENT_NODE) {
				str1 = dtm.getNamespaceURI(context);
			}
			else if (nodeType == DTM.ATTRIBUTE_NODE) {
				// This function always returns an empty string for namespace nodes.
				// We check for those here. Fix inspired by Davanum Srinivas.

				str1 = dtm.getNodeName(context);
				
				if (str1.startsWith("xmlns:") || str1.equals("xmlns")) {
					return new XSAnyURI("");
				}

				str1 = dtm.getNamespaceURI(context);
			}
			else {
				return new XSAnyURI("");
			}
		}
		else {
			throw new TransformerException("XPDY0002: An XPath function 'namespace-uri' has been called with an absent context item.", srcLocator); 
		}

		return ((str1 == null) ? new XSAnyURI("") : new XSAnyURI(str1));
	}
}
