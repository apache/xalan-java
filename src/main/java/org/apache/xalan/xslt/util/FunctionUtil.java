/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xalan.xslt.util;

import java.util.Arrays;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemTemplate;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.TemplateList;
import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xml.utils.QName;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.compiler.FunctionTable;
import org.apache.xpath.compiler.Keywords;
import org.apache.xpath.compiler.XPathParser;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.composite.XPathSequenceType;
import org.apache.xpath.composite.XPathSequenceTypeSupport;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.XSL3FunctionService;
import org.apache.xpath.functions.XSLFunctionBuilder;
import org.apache.xpath.patterns.NodeTest;

/**
 * Class definition, providing utility methods to support 
 * implementing XSL function processing within Xalan-J 
 * XSL 3 processor implementation.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FunctionUtil {
	
    /**
     * Method definition, to get xsl:function's compiled ElemFunction object, 
     * given a NodeTest expression.  
     * 
     * @param nodeTest							   A NodeTest object instance constructed from XPath 
     *                                             named function reference like fn0:abc#1.
     * @param srcLocator						   SourceLocator object in XPath context
     * @return									   An ElemFunction object if available, otherwise null
     * 
     * @throws javax.xml.transform.TransformerException
     */
    public static ElemFunction getElemFunctionFromNodeTestExpression(NodeTest nodeTest, SourceLocator srcLocator) 
    																							               throws javax.xml.transform.TransformerException {

    	ElemFunction result = null;

    	String funcNameRef = nodeTest.getLocalName();
    	String funcNamespace = nodeTest.getNamespace();
    	
    	String funcExpandedNameStr = null;
		
		if (funcNamespace != null) {
		   funcExpandedNameStr = "Q{" + funcNamespace + "}" + funcNameRef;  
		}
		else {
		   funcExpandedNameStr = funcNameRef; 
		}

    	ExpressionNode expressionNode = nodeTest.getExpressionOwner();
    	ExpressionNode stylesheetRootNode = null;
    	
    	while (expressionNode != null) {
    		stylesheetRootNode = expressionNode;
    		expressionNode = expressionNode.exprGetParent();                     
    	}

    	StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;  	    	  

    	if (stylesheetRoot != null) {
    		TemplateList templateList = stylesheetRoot.getTemplateListComposed();  		  
    		XSL3FunctionService xslFunctionService = XSLFunctionBuilder.getXSLFunctionService();  		  
    		
    		if (xslFunctionService.isFuncArityWellFormed(funcNameRef)) {        	   
    			int hashCharIdx = funcNameRef.indexOf('#');
    			String funcNameRef2 = funcNameRef.substring(0, hashCharIdx);
    			int funcArity = Integer.valueOf(funcNameRef.substring(hashCharIdx + 1));        		   
    			
    			ElemTemplate elemTemplate = templateList.getXslFunction(new QName(funcNamespace, funcNameRef2), funcArity);        		   
    			
    			if (elemTemplate != null) {
    				result = (ElemFunction)elemTemplate;
    				
    				int xslFuncDefnParamCount = result.getArity();                      
    				String str = funcNameRef.substring(hashCharIdx + 1);
    				int funcRefParamCount = (Integer.valueOf(str)).intValue();
    				
    				if (funcRefParamCount != xslFuncDefnParamCount) {    					    					
    					throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
    																													                                          + "definition.", srcLocator); 
    				}
    			}
    			else {
    				throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
			                                                                                                                                                  + "definition.", srcLocator);
    			}
    		}
    		else {
    			throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
    																															                          + "definition.", srcLocator);
    		}
    	}

    	return result;  	  
    }
    
    /**
     * Method definition, to verify whether an XSL function declaration exists,
     * (an XPath built-in function, or an XSL stylesheet function) corresponding 
     * to the supplied xdm function item object instance XPath3NamedFunctionReference. 
     * 
     * @param xpath3NamedFuncRef                    The supplied xdm function item object
     *                                              instance corresponding to class 
     *                                              XPath3NamedFunctionReference. 
     * @param xctxt                                 An XPath context object
     * @return                                      The supplied XPath3NamedFunctionReference 
     *                                              object instance itself, or an exception is
     *                                              thrown.
     * @throws TransformerException
     */
    public static XPath3NamedFunctionReference verifyXPath3NamedFunctionRef(XPath3NamedFunctionReference xpath3NamedFuncRef, 
    		                                                                                            XPathContext xctxt) throws TransformerException {
    	
    	XPath3NamedFunctionReference result = null;

    	SourceLocator srcLocator = xctxt.getSAXLocator(); 

    	String funcLocalName = xpath3NamedFuncRef.getFuncLocalName();
    	String funcNamespace = xpath3NamedFuncRef.getFuncNamespace();

    	short runTimeArity = xpath3NamedFuncRef.getRuntimeArity();
    	int fnConcatRuntimeArity = xpath3NamedFuncRef.getFnConcatRuntimeArity();

    	String funcExpandedQNameStr = null;				  				  

    	int funcEffectiveRuntimeArity = (fnConcatRuntimeArity != 0) ? fnConcatRuntimeArity : runTimeArity;

    	FunctionTable funcTable = xctxt.getFunctionTable();

    	if (funcNamespace == null) {
    		funcExpandedQNameStr = "Q{" + XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI + "}" + funcLocalName 
    				                                                                           + "#" + funcEffectiveRuntimeArity;  
    	}
    	else {
    		funcExpandedQNameStr = "Q{" + funcNamespace + "}" + funcLocalName + "#" + funcEffectiveRuntimeArity; 
    	}

    	if ((funcNamespace == null) || (XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(funcNamespace)) {
    		int funcToken = XPathParser.getFunctionToken(funcLocalName, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);

    		if (funcToken != -1) {
    			verifyXPathBuiltInFnArity(funcLocalName, funcExpandedQNameStr, funcEffectiveRuntimeArity, funcTable, funcToken, srcLocator);
    		}
    		else {
    			throw new TransformerException("XPST0017 : An XPath function " + funcExpandedQNameStr + " referred by, an "
																				    				  + "XPath 3.1 named function reference "
																				    				  + "not found.", srcLocator);													 
    		}
    	}
    	else if (funcNamespace != null) {
    		int funcToken = XPathParser.getFunctionToken(funcLocalName, funcNamespace);

    		if (funcToken != -1) {
    			verifyXPathBuiltInFnArity(funcLocalName, funcExpandedQNameStr, funcEffectiveRuntimeArity, funcTable, funcToken, srcLocator); 
    		}
    		else if ((XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(funcNamespace)) {						 						 
    			List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);						 
    			String nsPrefix = XslTransformEvaluationHelper.getPrefixFromNsUri(funcNamespace, prefixTable);

    			String str1 = (nsPrefix + ":" + funcLocalName);						 

    			XPathSequenceType xpathSeqType = null;

    			try {
    				xpathSeqType = XPathSequenceTypeSupport.getSequenceTypeDataFromSeqTypeStr(str1, xctxt, srcLocator);
    			}
    			catch (TransformerException ex) {
    				// No op 
    			}

    			if ((xpathSeqType == null) || (xpathSeqType.getBuiltInSequenceType() == 0) || (funcEffectiveRuntimeArity != 1)) {
    				throw new TransformerException("XPST0017 : An XPath function " + funcExpandedQNameStr + " referred by, an "
																			    						  + "XPath 3.1 named function reference "
																			    						  + "not found.", srcLocator); 
    			}
    		}
    		else if (XslTransformData.m_stylesheetRoot != null) {
    			StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;

    			QName qName = new QName(funcNamespace, funcLocalName);                    	 
    			ElemFunction elemFunction = stylesheetRoot.getXslFunction(qName, funcEffectiveRuntimeArity);

    			if (elemFunction == null) {
    				throw new TransformerException("XPST0017 : An XPath function " + funcExpandedQNameStr + " referred by, an "
																			    						  + "XPath 3.1 named function reference "
																			    						  + "not found.", srcLocator); 
    			}
    		}
    	}				 				  				  

    	result = xpath3NamedFuncRef;

    	return result; 
    }
    
    /**
     * Method definition, to verify an XPath built-in function's 
     * arity corresponding to the, arity value specified by XPath 
     * named function reference object.
     * 
     * @param funcLocalName                         An XPath function's local name
     * @param funcExpandedQNameStr                  An XPath function's expanded QName 
     *                                              string value.
     * @param funcEffectiveRuntimeArity             An XPath function's run-time arity
     *                                              value.
     * @param funcTable                             Xalan-J, XPath function table
     * @param funcToken                             XPath function's integer value id,
     *                                              within Xalan-J function table. 
     * @param srcLocator                            An XSL source locator object
     * @throws TransformerException
     */
    private static void verifyXPathBuiltInFnArity(String funcLocalName, String funcExpandedQNameStr, int funcEffectiveRuntimeArity, 
    		                                                                                        FunctionTable funcTable, int funcToken, 
    		                                                                                        SourceLocator srcLocator) throws TransformerException {
    	Function function = funcTable.getFunction(funcToken);

    	if ((Keywords.FUNC_CONCAT_STRING).equals(funcLocalName)) {
    		int minArity = function.getMinArity();
    		int maxArity = function.getMaxArity();

    		if (!((funcEffectiveRuntimeArity >= minArity) && (funcEffectiveRuntimeArity <= maxArity))) {
    			throw new TransformerException("XPST0017 : An XPath function " + funcExpandedQNameStr + " referred by, an "
																			    					  + "XPath 3.1 named function reference "
																			    					  + "not found.", srcLocator); 
    		}
    	}
    	else {
    		Short[] arityArr = function.getArity();
    		List<Short> arityList = Arrays.asList(arityArr);

    		if (!arityList.contains(Short.valueOf((short)funcEffectiveRuntimeArity))) {
    			throw new TransformerException("XPST0017 : An XPath function " + funcExpandedQNameStr + " referred by, an "
																		    					      + "XPath 3.1 named function reference "
																		    					      + "not found.", srcLocator); 
    		}
    	}
    }

}
