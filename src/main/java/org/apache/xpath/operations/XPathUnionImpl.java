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
package org.apache.xpath.operations;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

/**
 * Class definition, to implement XPath 3.1 operators '|' 
 * & 'union'.
 * 
 * The XPath operators '|' & 'union' are synonyms for each 
 * other to perform union between two xdm node sets, by node 
 * identity.
 * 
 * This class, augments functionality provided by class method 
 * UnionPathIterator.createUnionIterator(..) that also does union 
 * between two xdm node sets, and has been available since Xalan-J 
 * XSLT 1.0 implementation.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathUnionImpl extends Expression
{
    
  private static final long serialVersionUID = 5559048164177617210L;
  
  /**
   * Class field, representing XPath expression string,
   * which is XPath operator 'union' first operand.
   */
  private java.lang.String m_lstr = null;
  
  /**
   * Class field, representing XPath expression string,
   * which is XPath operator 'union' second operand.
   */
  private java.lang.String m_rstr = null;
  
  // Class field, used to resolve variable references 
  // within an XPath expression.
  private Vector m_vars;
  
  // Class field, used to resolve variable references 
  // within an XPath expression.
  private int m_globals_size;
  
  /**
   * Default constructor.
   */
  public XPathUnionImpl() {
	 // no op  
  }
  
  /**
   * Class constructor.
   */
  public XPathUnionImpl(java.lang.String lStr, java.lang.String rStr) {
	  m_lstr = lStr;
	  m_rstr = rStr;
  }

  /**
   * Method definition, to find result of XPath 3.1 operators 
   * '|' & 'union'.
   *  
   * @throws javax.xml.transform.TransformerException
   */
  public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException 
  {
	  XObject result = null;
	  
	  final int sourceNode = xctxt.getCurrentNode();

	  SourceLocator srcLocator = xctxt.getSAXLocator();
	  
	  boolean isSuffixFuncPattern = false;
	  
	  m_lstr = normalizeStrBoundaryParens(m_lstr.trim());
	  
	  m_rstr = normalizeStrBoundaryParens(m_rstr.trim());
	  
      List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
	  
      if (prefixTable != null) {
    	  m_lstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_lstr, prefixTable); 

    	  m_rstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_rstr, prefixTable);
      }
	  
	  int idx = m_lstr.lastIndexOf("/");
	  
	  // Regex pattern for strings like, text(), node()
	  java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(".*\\(\\s*\\)");
	  
	  // A java.util.List object, that shall contain list of
	  // XML node handles for result of XPath 3.1 operator 'union'.
	  
	  List<Integer> nodeHandleResultLst = new ArrayList<Integer>();
	  
	  XMLNodeCursorImpl xmlNodeCursorImpl = null;
	  
	  if (idx > 0) {
		  java.lang.String str1 = (m_lstr.substring(0, idx)).trim();
		  java.lang.String str2 = (m_lstr.substring(idx + 1)).trim();

		  java.util.regex.Matcher matcher = pattern.matcher(str2);	  
		  
		  if (matcher.matches()) {
			  // The supplied XPath expression string is like,
			  // /m/n/text() etc.			  
			  isSuffixFuncPattern = true;  
		  }

		  XPath xpathObj1 = null;

		  if (isSuffixFuncPattern) {
			  str1 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str1, prefixTable);

			  xpathObj1 = new XPath(str1, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
			  
		  }
		  else {
			  m_lstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_lstr, prefixTable);

			  xpathObj1 = new XPath(m_lstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			  
		  }

		  if (m_vars != null) {
			  xpathObj1.fixupVariables(m_vars, m_globals_size);
		  }		  

		  XObject xObj1 = xpathObj1.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
		  
		  if (xObj1 instanceof XMLNodeCursorImpl) {
			  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj1; 
			  
			  if (isSuffixFuncPattern) {				  				  
				  DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
				  
				  int nextNode = DTM.NULL;
				  
				  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
					 str2 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str2, prefixTable);
					 str2 = str2.replaceAll("\\s*", "");
					 
					 XPath xpath_a = new XPath(str2, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					 
					 xctxt.pushCurrentNode(nextNode);
					 
					 try {
						 XObject xObj = xpath_a.execute(xctxt, nextNode, xctxt.getNamespaceContext());
						 
						 if (xObj instanceof XMLNodeCursorImpl) {
							XMLNodeCursorImpl xmlNodeCursorImpl2 = (XMLNodeCursorImpl)xObj;
							DTMCursorIterator dtmCursorIterator2 = xmlNodeCursorImpl2.iter();
							
							int nextNode2 = DTM.NULL;
							
							while ((nextNode2 = dtmCursorIterator2.nextNode()) != DTM.NULL) {
							   nodeHandleResultLst.add(nextNode2);
							}
						 }
						 else {
							// error 
						 }
					 }
					 finally {
						 xctxt.popCurrentNode(); 
					 }
				  }
			  }
			  else {
				  DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
				  
				  int nextNode = DTM.NULL;
				  
				  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
					  nodeHandleResultLst.add(nextNode); 
				  }
			  }
	      }
		  
		  isSuffixFuncPattern = false;

		  int idx2 = m_rstr.lastIndexOf("/");
		  
		  java.lang.String str3 = null;
		  java.lang.String str4 = null;
		  
		  if (idx2 != -1) {
			  str3 = (m_rstr.substring(0, idx2)).trim();
			  str4 = (m_rstr.substring(idx2 + 1)).trim();

			  matcher = pattern.matcher(str4);	  
			  
			  if (matcher.matches()) {
				 // The supplied XPath expression string is like,
				 // /m/n/text() etc.
				 isSuffixFuncPattern = true;  
			  }
		  }

		  XPath xpathObj2 = null;

		  if (isSuffixFuncPattern) {
			  str3 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str3, prefixTable);

			  xpathObj2 = new XPath(str3, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			  
		  }
		  else {
			  m_rstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_rstr, prefixTable);
			  
			  xpathObj2 = new XPath(m_rstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			   
		  }

		  if (m_vars != null) {
			  xpathObj2.fixupVariables(m_vars, m_globals_size);
		  }

		  XObject xObj2 = xpathObj2.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
		  
		  if (xObj2 instanceof XMLNodeCursorImpl) {
			  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj2;
			  
			  if (isSuffixFuncPattern) {
				  DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
				  
				  int nextNode = DTM.NULL;
				  
				  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
					 str4 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str4, prefixTable);
					 str4 = str4.replaceAll("\\s*", "");
					 
					 XPath xpath_a = new XPath(str4, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					 
					 xctxt.pushCurrentNode(nextNode);
					 
					 try {
						 XObject xObj = xpath_a.execute(xctxt, nextNode, xctxt.getNamespaceContext());
						 
						 if (xObj instanceof XMLNodeCursorImpl) {
							XMLNodeCursorImpl xmlNodeCursorImpl2 = (XMLNodeCursorImpl)xObj;
							DTMCursorIterator dtmCursorIterator2 = xmlNodeCursorImpl2.iter();
							
							int nextNode2 = DTM.NULL;
							
							while ((nextNode2 = dtmCursorIterator2.nextNode()) != DTM.NULL) {
							   nodeHandleResultLst.add(nextNode2);
							}
						 }
						 else {
							// error 
						 }
					 }
					 finally {
						 xctxt.popCurrentNode(); 
					 }
				  }
			  }
			  else {
				  DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
				  
				  int nextNode = DTM.NULL;
				  
				  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
					  nodeHandleResultLst.add(nextNode); 
				  }
			  }
		  }
	  }
	  else if (idx == 0) {
		  /**
		   * There's a character '/' (there's, only one character '/') 
		   * at, beginning of an XPath expression string.
		   */
		  		  
		  m_lstr = m_lstr.replaceAll("\\s*", "");
		  
		  m_lstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_lstr, prefixTable);

		  XPath xpathObj1 = new XPath(m_lstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);		  
		  
		  XObject xObj1 = xpathObj1.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
		  
		  DTMCursorIterator dtmCursorIterator = null;
		  int nextNode = DTM.NULL;
		  
		  if (xObj1 instanceof XMLNodeCursorImpl) {
			  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj1;
			  dtmCursorIterator = xmlNodeCursorImpl.iter();
			  
			  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
				  nodeHandleResultLst.add(nextNode); 
			  }
	      }
		  
		  int idx2 = m_rstr.lastIndexOf("/");
		  
		  if (idx2 > 0) {
			  java.lang.String str1 = (m_rstr.substring(0, idx)).trim();
			  java.lang.String str2 = (m_rstr.substring(idx + 1)).trim();

			  java.util.regex.Matcher matcher = pattern.matcher(str2);	  
			  
			  if (matcher.matches()) {
				  // The supplied XPath expression string is like,
				  // /m/n/text() etc.			  
				  isSuffixFuncPattern = true;  
			  }

			  XPath xpathObj2 = null;

			  if (isSuffixFuncPattern) {
				  str1 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str1, prefixTable);

				  xpathObj2 = new XPath(str1, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);				  
			  }
			  else {
				  m_rstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_rstr, prefixTable);

				  xpathObj2 = new XPath(m_rstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);				    
			  }

			  if (m_vars != null) {
				  xpathObj2.fixupVariables(m_vars, m_globals_size);
			  }
			  
			  XObject xObj2 = xpathObj2.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
			  
			  if (xObj2 instanceof XMLNodeCursorImpl) {
				  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj2; 
				  
				  if (isSuffixFuncPattern) {
					  dtmCursorIterator = xmlNodeCursorImpl.iter();
					  
					  nextNode = DTM.NULL;
					  
					  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
						 str2 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(str2, prefixTable);
						 str2 = str2.replaceAll("\\s*", "");
						 
						 XPath xpath_a = new XPath(str2, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
						 
						 xctxt.pushCurrentNode(nextNode);
						 
						 try {
							 XObject xObj = xpath_a.execute(xctxt, nextNode, xctxt.getNamespaceContext());
							 
							 if (xObj instanceof XMLNodeCursorImpl) {
								XMLNodeCursorImpl xmlNodeCursorImpl2 = (XMLNodeCursorImpl)xObj;
								DTMCursorIterator dtmCursorIterator2 = xmlNodeCursorImpl2.iter();
								
								int nextNode2 = DTM.NULL;
								
								while ((nextNode2 = dtmCursorIterator2.nextNode()) != DTM.NULL) {
								   nodeHandleResultLst.add(nextNode2);
								}
							 }
							 else {
								// error 
							 }
						 }
						 finally {
							 xctxt.popCurrentNode(); 
						 }
					  }
				  }
				  else {
					  dtmCursorIterator = xmlNodeCursorImpl.iter();
					  
					  nextNode = DTM.NULL;
					  
					  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
						  nodeHandleResultLst.add(nextNode); 
					  }
				  }
		      }
		  }
		  else if (idx2 == 0) {
			  m_rstr = m_rstr.replaceAll("\\s*", "");
			  
			  m_rstr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_rstr, prefixTable);
			  
			  XPath xpathObj2 = new XPath(m_rstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			  
			  
			  XObject xObj2 = xpathObj2.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
			  
			  if (xObj2 instanceof XMLNodeCursorImpl) {
				  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj2;
				  dtmCursorIterator = xmlNodeCursorImpl.iter();
				  
				  nextNode = DTM.NULL;
				  
				  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
					  nodeHandleResultLst.add(nextNode); 
				  }
		      }
		  }
	  }
	  else {
		  XPath xpathObj1 = new XPath(m_lstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			  

		  if (m_vars != null) {
			  xpathObj1.fixupVariables(m_vars, m_globals_size);
		  }		  

		  XObject xObj1 = xpathObj1.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
		  
		  DTMCursorIterator dtmCursorIterator = null;
		  int nextNode = DTM.NULL;
		  
		  if (xObj1 instanceof ResultSequence) {
			  ResultSequence rSeq1 = (ResultSequence)xObj1;

			  xObj1 = XslTransformEvaluationHelper.getXNodeSetFromResultSequence(rSeq1, xctxt.getDTMManager());

			  if ((rSeq1.size() > 0) && (xObj1 == null)) {
				  throw new TransformerException("XPTY0004 : An XPath 3.1 operator '|', or 'union' first operand "
						                                                                                         + "is not a node.", srcLocator); 
			  }
		  }
		  else if (!(xObj1 instanceof XMLNodeCursorImpl)) {
			  throw new TransformerException("XPTY0004 : An XPath 3.1 operator '|', or 'union' first operand "
                                                                                                             + "is not a node.", srcLocator);
		  }
		  
		  if (xObj1 instanceof XMLNodeCursorImpl) {
			  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj1;
			  dtmCursorIterator = xmlNodeCursorImpl.iter();
			  
			  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
				  nodeHandleResultLst.add(nextNode); 
			  }
	      }
		  
		  XPath xpathObj2 = new XPath(m_rstr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);			  

		  if (m_vars != null) {
			  xpathObj2.fixupVariables(m_vars, m_globals_size);
		  }		  

		  XObject xObj2 = xpathObj2.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
		  
		  if (xObj2 instanceof ResultSequence) {
			  ResultSequence rSeq1 = (ResultSequence)xObj2;

			  xObj2 = XslTransformEvaluationHelper.getXNodeSetFromResultSequence(rSeq1, xctxt.getDTMManager());

			  if ((rSeq1.size() > 0) && (xObj2 == null)) {
				  throw new TransformerException("XPTY0004 : An XPath 3.1 operator '|', or 'union' second operand "
						                                                                                          + "is not a node.", srcLocator); 
			  }
		  }
		  else if (!(xObj2 instanceof XMLNodeCursorImpl)) {
			  throw new TransformerException("XPTY0004 : An XPath 3.1 operator '|', or 'union' second operand "
                                                                                                              + "is not a node.", srcLocator);
		  }
		  
		  if (xObj2 instanceof XMLNodeCursorImpl) {
			  xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj2;
			  dtmCursorIterator = xmlNodeCursorImpl.iter();
			  
			  while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
				  nodeHandleResultLst.add(nextNode); 
			  }
	      }
	  }
	  
	  /**
	   * Remove duplicates from nodeHandleResult, and sort resulting 
	   * node handles in XML document order, as specified by 
	   * XPath 3.1 spec.
	   */
	  
	  List<Integer> list2 = new ArrayList<Integer>();
	  int size2 = nodeHandleResultLst.size();
	  
	  if (size2 > 0) {
		  for (int a1 = 0; a1 < size2; a1++) {
			  Integer x1 = nodeHandleResultLst.get(a1);
			  
			  if (list2.isEmpty()) {
				  list2.add(x1);
			  }
			  else if (!list2.contains(x1)) {
				  list2.add(x1);
			  }
		  }

		  list2.sort(null);

		  result = new XMLNodeCursorImpl(list2, xctxt);
	  }
	  else {
		  result = new ResultSequence();
	  }

	  return result;
  }

  public java.lang.String getLstr() {
	  return m_lstr;
  }

  public void setLstr(java.lang.String lstr) {
	  this.m_lstr = lstr;
  }

  public java.lang.String getRstr() {
	  return m_rstr;
  }

  public void setRstr(java.lang.String rstr) {
	  this.m_rstr = rstr;
  }

  @Override
  public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
	  // no op
  }

  @Override
  public void fixupVariables(Vector vars, int globalsSize) {
	  m_vars = (Vector)(vars.clone());
      m_globals_size = globalsSize;
  }

  @Override
  public boolean deepEquals(Expression expr) {
	  // no op
	  return false;
  }

}
