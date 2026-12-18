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

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemTemplate;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.TemplateList;
import org.apache.xml.utils.QName;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.functions.XSL3FunctionService;
import org.apache.xpath.functions.XSLFunctionBuilder;
import org.apache.xpath.patterns.NodeTest;

/**
 * Class definition, to implement function processing support,
 * within Xalan-J XSL 3 processor implementation.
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

}
