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
package org.apache.xpath.functions.string;

import java.net.URI;
import java.net.URL;

import javax.xml.transform.SourceLocator;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathCollationSupport;
import org.apache.xpath.XPathContext;
import org.apache.xpath.functions.FuncArgPlaceholder;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.operations.Variable;
import org.apache.xpath.res.XPATHErrorResources;

import xml.xpath31.processor.types.XSBoolean;

/**
 * Implementation of XPath 3.1 function fn:contains.
 * 
 * @xsl.usage advanced
 */
public class FuncContains extends XSL3StringCollationAwareFunction
{
  
  static final long serialVersionUID = 5084753781887919723L;
  
  /**
   * Class constructor.
   */
  public FuncContains() {
	 m_arity = new Short[] { 2, 3 };
  }
  
  /**
   * The number of arguments passed to the fn:contains function 
   * call.
   */
  private int numOfArgs = 0;

  /**
   * Evaluate the function. The function must return a valid object.
   * 
   * @param xctxt                        An XPath context object
   * @return                             A valid XObject
   *
   * @throws javax.xml.transform.TransformerException
   */
  public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException
  {    
	  XObject result = null;

	  SourceLocator srcLocator = xctxt.getSAXLocator();

	  /**
	   * An XPath expression FuncArgPlaceholder if not null, for one or more of
	   * the function arguments, signifies that the corresponding function argument
	   * has been specified as ? i.e the function call is a partial function
	   * application. In this case, fn:contains function returns its result as an
	   * instance of XPathInlineFunction object.
	   */

	  String arg0StrValue = null;
	  
	  if ((m_arg0 != null) && !(m_arg0 instanceof FuncArgPlaceholder)) {
		  if (m_arg0 instanceof Variable) {
			  XObject xObj0 = getFunctionArgEffectiveValue(m_arg0, xctxt);

			  arg0StrValue = XslTransformEvaluationHelper.getStrVal(xObj0);
		  }
		  else {
			  arg0StrValue = getArgStringValue(xctxt, m_arg0);
		  }		  		  
	  }

	  String arg1StrValue = null;
	  
	  if ((m_arg1 != null) && !(m_arg1 instanceof FuncArgPlaceholder)) {
		  if (m_arg1 instanceof Variable) {
			  XObject xObj1 = getFunctionArgEffectiveValue(m_arg1, xctxt);

			  Object obj2 = xObj1.object();
			  
			  if (!(obj2 instanceof FuncArgPlaceholder)) {
				  arg1StrValue = XslTransformEvaluationHelper.getStrVal(xObj1);
			  }	    		
		  }
		  else {
			  arg1StrValue = getArgStringValue(xctxt, m_arg1);
		  }		  		 
	  }
	  
	  if ((arg0StrValue != null) && (arg1StrValue != null)) {
		  if ((arg0StrValue.length() == 0) && (arg1StrValue.length() == 0)) {
			  result = new XSBoolean(true);

			  return result;
		  }
	  }
	  
	  if ((arg0StrValue != null) && (arg0StrValue.length() == 0)) {
		  result = new XSBoolean(false);

		  return result;
	  }

	  if ((arg1StrValue != null) && (arg1StrValue.length() == 0)) {
		  result = new XSBoolean(true);

		  return result;
	  }

	  String collationUri = null;	        
	  
	  if ((m_arg2 != null) && !(m_arg2 instanceof FuncArgPlaceholder)) {
		  if (m_arg2 instanceof Variable) {
			  XObject xObj2 = getFunctionArgEffectiveValue(m_arg2, xctxt);

			  Object obj2 = xObj2.object();
			  
			  if (!(obj2 instanceof FuncArgPlaceholder)) {
				  collationUri = XslTransformEvaluationHelper.getStrVal(xObj2);
			  }	    		
		  }
		  else {
			  collationUri = getArgStringValue(xctxt, m_arg2);
		  }
		  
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

	  if ((arg0StrValue != null) && (arg1StrValue != null)) {	    	
		  if (numOfArgs == 2) {
			  if ((arg0StrValue.length() == 0) && (arg1StrValue.length() == 0)) {
				  result = new XSBoolean(true);
			  }
			  else {	
				  int index = arg0StrValue.indexOf(arg1StrValue);
				  result = ((index > -1) ? new XSBoolean(true) : new XSBoolean(false));
			  }
		  }
		  else if (collationUri != null) {
			  XPathCollationSupport xPathCollationSupport = xctxt.getXPathCollationSupport();	    	

			  result = new XSBoolean(false);

			  int arg0StrLength = arg0StrValue.length();
			  
			  for (int idx = 0; idx < arg0StrLength; idx++) {
				  int temp1 = idx;
				  
				  for (int idx2 = temp1; idx2 < arg0StrLength; idx2++) {
					  String tempStr = arg0StrValue.substring(temp1, idx2 + 1);
					  int comparisonResult = xPathCollationSupport.compareStringsUsingCollation(tempStr, arg1StrValue, collationUri);
					  
					  if (comparisonResult == 0) {
						  result = new XSBoolean(true);
						  
						  break;
					  }
				  }

				  if (((XSBoolean)result).bool()) {
					  break;
				  }
			  }	
		  }
		  else {
			  String xpathInlineFuncExprStr = "function($collation) { contains('" + arg0StrValue + "', '" + arg1StrValue + "', $collation) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
	  }
	  else if ((arg0StrValue == null) && (arg1StrValue != null)) {
		  if (numOfArgs == 2) {
			  String xpathInlineFuncExprStr = "function($arg0) { contains($arg0, '" + arg1StrValue + "') }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else if (collationUri != null) {
			  String xpathInlineFuncExprStr = "function($arg0) { contains($arg0, '" + arg1StrValue + "', '" + collationUri + "') }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else {
			  String xpathInlineFuncExprStr = "function($arg0, $arg2) { contains($arg0, '" + arg1StrValue + "', $arg2) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
	  }
	  else if ((arg0StrValue != null) && (arg1StrValue == null)) {
		  if (numOfArgs == 2) {
			  String xpathInlineFuncExprStr = "function($arg1) { contains('" + arg0StrValue + "', $arg1) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else if (collationUri != null) {
			  String xpathInlineFuncExprStr = "function($arg1) { contains('" + arg0StrValue + "', $arg1, '" + collationUri + "') }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else {
			  String xpathInlineFuncExprStr = "function($arg1, $collation) { contains('" + arg0StrValue + "', $arg1, $collation) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
	  }
	  else if ((arg0StrValue == null) && (arg1StrValue == null)) {
		  if (numOfArgs == 2) {
			  String xpathInlineFuncExprStr = "function($arg0, $arg1) { contains($arg0, $arg1) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else if (collationUri != null) {
			  String xpathInlineFuncExprStr = "function($arg0, $arg1) { contains($arg0, $arg1, '" + collationUri + "') }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
		  else {
			  String xpathInlineFuncExprStr = "function($arg0, $arg1, $collation) { contains($arg0, $arg1, $collation) }";

			  XPath xpathObj = new XPath(xpathInlineFuncExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

			  result = xpathObj.execute(xctxt, DTM.NULL, null);
		  }
	  }

	  return result;
  }
  
  /**
   * Check that the number of arguments passed to this function is correct.
   *
   * @param argNum The number of arguments that is being passed to the function.
   *
   * @throws WrongNumberArgsException
   */
  public void checkNumberArgs(int argNum) throws WrongNumberArgsException
  {	  	  
	  numOfArgs = argNum; 
  }
  
  /**
   * Constructs and throws a WrongNumberArgException with the appropriate
   * message for this function object.
   *
   * @throws WrongNumberArgsException
   */
  protected void reportWrongNumberArgs() throws WrongNumberArgsException {
      throw new WrongNumberArgsException(XSLMessages.createXPATHMessage(
                                                                       XPATHErrorResources.ER_TWO_OR_THREE, 
                                                                       null));
  }
  
}
