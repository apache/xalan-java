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
package org.apache.xpath.functions;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URL;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xerces.dom.ElementImpl;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.utils.Constants;
import org.apache.xpath.Expression;
import org.apache.xpath.XPathCollationSupport;
import org.apache.xpath.XPathContext;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.functions.hof.FuncSort;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathMap;
import org.apache.xpath.objects.XString;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import xml.xpath31.processor.types.XSAnyAtomicType;
import xml.xpath31.processor.types.XSBoolean;
import xml.xpath31.processor.types.XSString;

/**
 * Implementation of an XPath 3.1 function fn:deep-equal.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncDeepEqual extends FunctionMultiArgs {

  private static final long serialVersionUID = -7233896041672168880L;
  
  private XPathCollationSupport m_xpathCollationSupport = null;
  
  /**
   * Default constructor.
   */
  public FuncDeepEqual() {
	  m_arity = new Short[] {2, 3}; 
  }
  
  /**
   * Class constructor.
   */
  public FuncDeepEqual(XPathCollationSupport xPathCollationSupport) {
	  m_xpathCollationSupport = xPathCollationSupport; 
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
	    
	  XObject result = null;
	  
	  SourceLocator srcLocator = xctxt.getSAXLocator();
	  
	  if ((m_arg0 == null) || (m_arg1 == null)) {
		 throw new TransformerException("FOAP0001 : An XPath 3.1 function call 'deep-equal' requires two or three arguments.", srcLocator);  
	  }
	  
	  try {	  
		  XObject xObjArg0 = getFunctionArgEffectiveValue(m_arg0, xctxt);
		  
		  XObject xObjArg1 = getFunctionArgEffectiveValue(m_arg1, xctxt);
		  
		  if ((xObjArg0 instanceof XPathArray) && (xObjArg1 instanceof XPathArray)) {
			 xObjArg0 = ((XPathArray)xObjArg0).atomize();
			 
			 xObjArg1 = ((XPathArray)xObjArg1).atomize();
		  }
		  
          m_xpathCollationSupport = xctxt.getXPathCollationSupport();
		  
	      String collationUri = null;
	      
		  if (m_arg2 != null) {
			 // A collation uri has been, explicitly provided during 
			 // the function call fn:deep-equal.
			  
		     XObject collationXObj = getFunctionArgEffectiveValue(m_arg2, xctxt);
		     
		     collationUri = XslTransformEvaluationHelper.getStrVal(collationXObj);
		     
		     try {
		    	 URI uri = new URI(collationUri);

		    	 if (!uri.isAbsolute() && (xctxt.getStaticBaseUri() != null)) {
		    		 URI resolvedUri = (new URI(xctxt.getStaticBaseUri())).resolve(collationUri);
		    		 URL resolvedCollationUrl = resolvedUri.toURL();

		    		 collationUri = resolvedCollationUrl.toString(); 
		    	 }
		     }
		     catch (Exception ex) {
		    	 // No op 
		     }
		  }
		  else {
			 collationUri = xctxt.getDefaultCollation(); 
		  }
		  
		  if ((m_arg0 instanceof FuncRandomNumberGenerator) && (m_arg1 instanceof FuncRandomNumberGenerator)) {
			 FuncRandomNumberGenerator rng1 = (FuncRandomNumberGenerator)m_arg0;
			 
			 FuncRandomNumberGenerator rng2 = (FuncRandomNumberGenerator)m_arg1;
			 
			 Expression expr1 = rng1.getArg0();
			 
			 Expression expr2 = rng2.getArg0();
			 
			 // Two XPath function calls to, fn:random-number-generator with unequal
	    	 // seed values, result in boolean value 'false'.
			 
			 if ((expr1 != null) && (expr2 == null)) {
				XObject xObj = expr1.execute(xctxt);
				
				boolean temp1 = false;
				
				if (xObj instanceof ResultSequence) {
				   ResultSequence rSeq = (ResultSequence)xObj;				   
				   int size1 = rSeq.size();
				   
				   if (size1 == 0) {
					  temp1 = true;
				   }
				}
				 
				if (!temp1) {
					result = new XSBoolean(false);

					return result;
				}
			 }
			 else if ((expr1 == null) && (expr2 != null)) {
				 XObject xObj = expr2.execute(xctxt);

				 boolean temp1 = false;

				 if (xObj instanceof ResultSequence) {
					 ResultSequence rSeq = (ResultSequence)xObj;				   
					 int size1 = rSeq.size();

					 if (size1 == 0) {
						 temp1 = true;
					 }
				 }

				 if (!temp1) {
					 result = new XSBoolean(false);

					 return result;
				 }
			 }
			 else if ((expr1 != null) && (expr2 != null)) {
				 XObject xObj1 = expr1.execute(xctxt);

				 XObject xObj2 = expr2.execute(xctxt);

				 if ((xObj1 instanceof ResultSequence) && (xObj2 instanceof ResultSequence)) {
					 ResultSequence rSeq1 = (ResultSequence)xObj1; 
					 ResultSequence rSeq2 = (ResultSequence)xObj2;

					 if (rSeq1.size() != rSeq2.size()) {
						result = new XSBoolean(false);
							
						return result;  
					 }
				 }

				 if (!xObj1.vcEquals(xObj2, null, collationUri, true)) {
					 result = new XSBoolean(false);
						
					 return result;  
				 }
			 }
			 
			 if ((xObjArg0 instanceof ResultSequence) && (xObjArg1 instanceof ResultSequence)) {
				 ResultSequence rSeq1 = (ResultSequence)xObjArg0; 
				 ResultSequence rSeq2 = (ResultSequence)xObjArg1;

				 int size1 = rSeq1.size();
				 int size2 = rSeq2.size();

				 if (size1 == size2) {
					 FuncSort funcSort = new FuncSort();
					 funcSort.setArg0(rSeq1);				   
					 rSeq1 = (ResultSequence)(funcSort.execute(xctxt));

					 funcSort.setArg0(rSeq2);
					 rSeq2 = (ResultSequence)(funcSort.execute(xctxt));

					 boolean result1 = isXdmSequenceDeepEqual(rSeq1, rSeq2, xctxt, collationUri);

					 if (result1) {
						 result = new XSBoolean(true);
					 }
					 else {
						 result = new XSBoolean(false);
					 }
				 }
				 else {
					 result = new XSBoolean(false); 
				 }
				 
				 return result;
			 }
			 
			 return result;
		  }
		  
		  boolean isDeepEqual = true;
		  
		  if ((xObjArg0 instanceof XPathMap) && (xObjArg1 instanceof XPathMap)) {
			  // Checking whether, two xdm map values are deep equal
			  
			  Map<XObject,XObject> map1 = ((XPathMap)xObjArg0).getNativeMap(); 
			  Map<XObject,XObject> map2 = ((XPathMap)xObjArg1).getNativeMap();
			  
			  if (map1.size() == map2.size()) {
				 Set<XObject> set1 = map1.keySet();
				 
				 Iterator<XObject> iter1 = set1.iterator();
				 
				 while (iter1.hasNext()) {
					 XObject xObj1 = iter1.next();

					 if (map2.get(xObj1) != null) {
						 XObject XObjValue1 = map1.get(xObj1);
						 XObject XObjValue2 = map2.get(xObj1);
						 
						 if ((XObjValue1 instanceof ResultSequence) && (XObjValue2 instanceof ResultSequence)) {
							ResultSequence rSeq1 = (ResultSequence)XObjValue1;
							ResultSequence rSeq2 = (ResultSequence)XObjValue2;
							
							if (!isXdmSequenceDeepEqual(rSeq1, rSeq2, xctxt, collationUri)) {
								isDeepEqual = false;

								break;
							}
						 }
						 else if ((XObjValue1 instanceof ResultSequence) && !(XObjValue2 instanceof ResultSequence)) {
							ResultSequence rSeq1 = (ResultSequence)XObjValue1;
							
							if (rSeq1.size() == 1) {
							   XObject xObj = rSeq1.item(0);
							   
							   if (!xObj.vcEquals(XObjValue2, null, collationUri, true)) {
								   isDeepEqual = false;

								   break; 
							   } 
							}
							else {
							   isDeepEqual = false;

							   break;
							}
						 }
                         else if (!(XObjValue1 instanceof ResultSequence) && (XObjValue2 instanceof ResultSequence)) {
                        	 ResultSequence rSeq1 = (ResultSequence)XObjValue2;

                        	 if (rSeq1.size() == 1) {
                        		 XObject xObj = rSeq1.item(0);

                        		 if (!xObj.vcEquals(XObjValue1, null, collationUri, true)) {
                        			 isDeepEqual = false;

                        			 break; 
                        		 } 
                        	 }
                        	 else {
                        		 isDeepEqual = false;

                        		 break;
                        	 } 
						 }
                         else if (!XObjValue1.vcEquals(XObjValue2, null, collationUri, true)) {
                        	 isDeepEqual = false;

                        	 break;  
                         }
					 }
					 else {
						 isDeepEqual = false;

						 break;
					 }
				 }
			  }
			  else {
				 isDeepEqual = false;
			  }
		  }
		  else {
			  ResultSequence rSeq0 = XslTransformEvaluationHelper.getResultSequenceFromXObject(xObjArg0, xctxt);

			  int size1 = rSeq0.size();

			  for (int idx = 0; idx < size1; idx++) {
				  XObject xObj1 = rSeq0.item(idx);

				  if ((xObj1 instanceof XPathInlineFunction) || (xObj1 instanceof XPath3NamedFunctionReference)) {
					  throw new TransformerException("FOTY0015 : An XPath 3.1 function call 'deep-equal' has an argument, containing an xdm function item.", srcLocator);   
				  }
			  }

			  ResultSequence rSeq1 = XslTransformEvaluationHelper.getResultSequenceFromXObject(xObjArg1, xctxt);

			  int size2 = rSeq1.size();

			  for (int idx = 0; idx < size2; idx++) {
				  XObject xObj1 = rSeq1.item(idx);

				  if ((xObj1 instanceof XPathInlineFunction) || (xObj1 instanceof XPath3NamedFunctionReference)) {
					  throw new TransformerException("FOTY0015 : An XPath 3.1 function call 'deep-equal' has an argument, containing an xdm function item.", srcLocator);   
				  }
			  }		  		  

			  if (size1 == size2) {		 
				  isDeepEqual = isXdmSequenceDeepEqual(rSeq0, rSeq1, xctxt, collationUri);
			  }
			  else {
				  isDeepEqual = false;
			  }
		  }

		  if (isDeepEqual) {
			  result = new XSBoolean(true); 
		  }
		  else {
			  result = new XSBoolean(false); 
		  }
	 }
	 catch (Exception ex) {
		 throw new TransformerException(ex.getMessage(), srcLocator); 
	 }
	
	 return result;
  }

  /**
   * Method definition, to check whether two xdm sequences of same size
   * are deep equal.
   * 
   * @param seq1                               The first, supplied result sequence
   * @param seq2                               The second, supplied result sequence
   * @param xctxt                              An XPath context object
   * @param collationUri                       The collation uri
   * @return                                   Boolean value true or false
   * @throws TransformerException
   * @throws Exception
   */
  public boolean isXdmSequenceDeepEqual(ResultSequence seq1, ResultSequence seq2,
		                                                                        XPathContext xctxt, String collationUri) throws TransformerException, Exception {
	
	  boolean result = true;

	  int size1 = seq1.size();
	  
	  for (int idx1 = 0; idx1 < size1; idx1++) {
		  int size2 = seq2.size();
		  
		  for (int idx2 = 0; idx2 < size2; idx2++) {
			  if (idx1 == idx2) {
				  XObject item1 = seq1.item(idx1);
				  XObject item2 = seq2.item(idx2);

				  if ((item1 instanceof XSString) && (item2 instanceof XSString)) {
					  String str1 = ((((XSString)item1))).stringValue();
					  String str2 = ((((XSString)item2))).stringValue();
					  
					  int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(str1, str2, collationUri);
					  
					  if (strComparisonResult != 0) {
						  result = false;
						  
						  break;
					  }
				  }
				  else if ((item1 instanceof XSString) && (item2 instanceof XString)) {
					  String str1 = ((((XSString)item1))).stringValue();
					  String str2 = (((XString)item2)).str();
					  
					  int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(str1, str2, collationUri);
					  
					  if (strComparisonResult != 0) {
						  result = false;
						  
						  break;
					  }
				  }
				  else if ((item1 instanceof XString) && (item2 instanceof XSString)) {
					  String str1 = (((XString)item1)).str();
					  String str2 = ((((XSString)item2))).stringValue();
					  
					  int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(str1, str2, collationUri);
					  
					  if (strComparisonResult != 0) {
						  result = false;
						  
						  break;
					  }
				  }
				  else if ((item1 instanceof XString) && (item2 instanceof XString)) {
					  String str1 = (((XString)item1)).str();
					  String str2 = (((XString)item2)).str();
					  
					  int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(str1, str2, collationUri);
					  
					  if (strComparisonResult != 0) {
						  result = false;
						  
						  break;
					  }
				  }
				  else if ((item1 instanceof XSAnyAtomicType) && (item2 instanceof XMLNodeCursorImpl)) {
					  result = false;
					  
					  break; 
				  }
				  else if ((item1 instanceof XMLNodeCursorImpl) && (item2 instanceof XSAnyAtomicType)) {
					  result = false;
					  
					  break; 
				  }
				  else if ((item1 instanceof XMLNodeCursorImpl) && (item2 instanceof XMLNodeCursorImpl)) {
					  item1 = ((XMLNodeCursorImpl)item1).getFresh();
					  item2 = ((XMLNodeCursorImpl)item2).getFresh();
					  
					  DTMCursorIterator dtmIter1 = ((XMLNodeCursorImpl)item1).iterRaw();
					  DTMCursorIterator dtmIter2 = ((XMLNodeCursorImpl)item2).iterRaw();
					  
					  int nodeHandle1 = dtmIter1.nextNode();
					  int nodeHandle2 = dtmIter2.nextNode();
					  
					  DTM dtm1 = xctxt.getDTM(nodeHandle1);
					  Node node1 = dtm1.getNode(nodeHandle1);
					  DTM dtm2 = xctxt.getDTM(nodeHandle2);
					  Node node2 = dtm2.getNode(nodeHandle2);
					  
					  if (!isXdmNodeEqual(node1, node2, collationUri)) {
						  result = false;
						  
						  break; 
					  }	 
				  }
				  else if (!item1.vcEquals(item2, null, collationUri, true)) {
					  result = false;
					  
					  break;
				  }
			  }			 			 
		  }

		  if (!result) {
			  break; 
		  }
	  }

	  return result;
  }
  
  /**
   * Method definition, to check whether two XML dom nodes 
   * are equal.
   * 
   * @param node1							The first XML dom node
   * @param node2                           The second XML dom node
   * @param collationUri                    The collation uri
   * @return                                Boolean value true or false
   * @throws Exception
   */
  private boolean isXdmNodeEqual(Node node1, Node node2, String collationUri) throws Exception {
	 
	 boolean result = true;
	 
	 if ((node1.getNodeType() == Node.ELEMENT_NODE) && 
			                                       (node2.getNodeType() == Node.ELEMENT_NODE)) {
		String xmlStr1 = XslTransformEvaluationHelper.serializeXmlDomElementNode(node1);
		String xmlStr2 = XslTransformEvaluationHelper.serializeXmlDomElementNode(node2);
		
		result = isXmlDocumentStrEqual(xmlStr1, xmlStr2, collationUri);
	 }
	 else if ((node1.getNodeType() == Node.ATTRIBUTE_NODE) && 
			                                              (node2.getNodeType() == Node.ATTRIBUTE_NODE)) {
		String localName1 = node1.getLocalName();
		String nsUri1 = node1.getNamespaceURI();		
		String localName2 = node2.getLocalName();
		String nsUri2 = node2.getNamespaceURI();		
		
		if (localName1.equals(localName2)) {
		   if ((nsUri1 != null) && (nsUri2 != null) && !nsUri1.equals(nsUri2)) {
			  result = false;  
		   }
		   else if (((nsUri1 != null) && (nsUri2 == null)) || 
				                                		  ((nsUri1 == null) && (nsUri2 != null))) {
			  result = false; 
		   }
		}
		else {
		   result = false;
		}
		
		if (result) {
		   String node1StrVal = node1.getNodeValue();
		   String node2StrVal = node2.getNodeValue();
		   
		   int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(node1StrVal, node2StrVal, collationUri);
		   
		   if (strComparisonResult != 0) {
			  result = false;  
		   }
		}		
	 }
	 else if ((node1.getNodeType() == Node.TEXT_NODE) && 
			                                       (node2.getNodeType() == Node.TEXT_NODE)) {
		String node1StrVal = node1.getNodeValue();
		String node2StrVal = node2.getNodeValue();
		
		int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(node1StrVal, node2StrVal, collationUri);
		
		if (strComparisonResult != 0) {
		   result = false;  
		}
	 }
	 else if ((node1.getNodeType() == Node.COMMENT_NODE) && 
			                                          (node2.getNodeType() == Node.COMMENT_NODE)) {
		String node1StrVal = node1.getNodeValue();
		String node2StrVal = node2.getNodeValue();
		
		int strComparisonResult = m_xpathCollationSupport.compareStringsUsingCollation(node1StrVal, node2StrVal, collationUri);
		
		if (strComparisonResult != 0) {
		   result = false;  
		}
	 }
	 
	 return result; 
  }
  
  /**
   * Method definition, to check whether two XML documents represented
   * by the supplied XML document strings are equals.
   * 
   * @param xmlStr1                       XML document string one
   * @param xmlStr2                       XML document string two
   * @param collationUri                  The collation uri
   * @return                              Boolean value true or false
   * @throws Exception
   */
  private boolean isXmlDocumentStrEqual(String xmlStr1, String xmlStr2, String collationUri) throws Exception {
	 
	 boolean result = true;
	 
	 System.setProperty(Constants.XML_DOCUMENT_BUILDER_FACTORY_KEY, Constants.XML_DOCUMENT_BUILDER_FACTORY_VALUE);
	 
	 DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
	 dbf.setNamespaceAware(true);	 
	 DocumentBuilder dBuilder = dbf.newDocumentBuilder();
	 
	 Document document1 = dBuilder.parse(new ByteArrayInputStream(xmlStr1.getBytes()));
	 ElementImpl elem1 = (ElementImpl)(document1.getDocumentElement());
	 
	 Document document2 = dBuilder.parse(new ByteArrayInputStream(xmlStr2.getBytes()));
	 ElementImpl elem2 = (ElementImpl)(document2.getDocumentElement());
	 
	 /**
	  * The method 'isEqualNodeWithQName' used here, has been newly implemented
	  * within Xerces-J's class org.apache.xerces.dom.ElementImpl to support
	  * few of the use cases of XPath 3.1 fn:deep-equal function. The method
	  * 'isEqualNodeWithQName' used here is very similar to the standard
	  * XML dom method 'isEqualNode', except for few enhancements to compare
	  * XML namespace declarations on element nodes as specified for XPath 3.1
	  * fn:deep-equal function.
	  */
	 
	 result = elem1.isEqualNodeWithQName(elem2, collationUri);
	 
	 return result;
  }

  public XPathCollationSupport getXPathCollationSupport() {
	  return m_xpathCollationSupport;
  }

  public void setXPathCollationSupport(XPathCollationSupport xPathCollationSupport) {
	  this.m_xpathCollationSupport = xPathCollationSupport;
  }
  
}
