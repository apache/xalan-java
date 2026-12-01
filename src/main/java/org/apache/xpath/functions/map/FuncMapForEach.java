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
package org.apache.xpath.functions.map;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.Vector;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xml.dtm.DTM;
import org.apache.xml.utils.QName;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.functions.Function2Args;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.objects.XPathInlineFunctionParameter;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathMap;
import org.apache.xpath.operations.Variable;
import org.apache.xpath.res.XPATHErrorResources;
import org.apache.xpath.util.XPath3ExpressionUtil;

/**
 * Implementation of an XPath 3.1 function, map:for-each.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncMapForEach extends Function2Args {

	private static final long serialVersionUID = 4474670594915534994L;
	
	/**
	 * Class constructor.
	 */
	public FuncMapForEach() {
		m_arity = new Short[] { 2 };	
	}
	
	/**
	 * This class field is used during, XPath.fixupVariables(..) action 
	 * as performed within object of this class.  
	 */    
	private Vector m_vars;
	  
	/**
	 * This class field is used during, XPath.fixupVariables(..) action 
	 * as performed within object of this class.  
	 */
	private int m_globals_size;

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

		XObject arg0Obj = null;

		if (m_vars != null) {
		   m_arg0.fixupVariables(m_vars, m_globals_size);
		}

		if (m_arg0 instanceof XPathMap) {
		   arg0Obj = (XPathMap)m_arg0;              
		}
		else if (m_arg0 instanceof Variable) {
		   arg0Obj = getFunctionArgEffectiveValue(m_arg0, xctxt);
		   
		   if ((arg0Obj instanceof ResultSequence) && (((ResultSequence)arg0Obj).size() == 0)) {
			  throw new javax.xml.transform.TransformerException("XPTY0004 : An XPath 3.1 map function 'for-each' cannot have its first "
						    	  		                                                                                         + "argument as an empty sequence.", srcLocator);  
		   }
		   		   
		   if (!(arg0Obj instanceof XPathMap)) {
			  throw new javax.xml.transform.TransformerException("FORG0006: An XPath 3.1 map function 'for-each' has been called with its first argument "
                                                                                                                                 + "that is not an xdm map.", srcLocator); 
		   }
		}
		else {
		   arg0Obj = getFunctionArgEffectiveValue(m_arg0, xctxt);
		   
		   if ((arg0Obj instanceof ResultSequence) && (((ResultSequence)arg0Obj).size() == 0)) {
			  throw new javax.xml.transform.TransformerException("XPTY0004 : An XPath 3.1 map function 'for-each' cannot have its first "
							    	  		                                                                                         + "argument as an empty sequence.", srcLocator);  
		   }
		   
		   if (!(arg0Obj instanceof XPathMap)) {
			  throw new javax.xml.transform.TransformerException("FORG0006: An XPath 3.1 map function 'for-each' has been called with its first argument "
	                                                                                                                                 + "that is not an xdm map.", srcLocator); 
		   }
		}
		
		XPathMap arg0Map = (XPathMap)arg0Obj;
		
		if (arg0Map.size() == 0) {
		   result = new ResultSequence();
		   
		   return result;
		}
		
		if (m_arg1 instanceof XPathInlineFunction) {
			XPathInlineFunction inlineFuncArg = (XPathInlineFunction)m_arg1;
			verifyInlineFunctionParamCardinality(inlineFuncArg, srcLocator);
			
			result = evaluateFnMapforEach((XPathMap)arg0Obj, inlineFuncArg, xctxt); 
		}
		else if (m_arg1 instanceof Variable) {
			if (m_vars != null) {
				m_arg1.fixupVariables(m_vars, m_globals_size);
			}

			XObject arg1VarValue = getFunctionArgEffectiveValue(m_arg1, xctxt);
			
			if (arg1VarValue instanceof XPathInlineFunction) {
				XPathInlineFunction inlineFuncArg = (XPathInlineFunction)arg1VarValue;
				verifyInlineFunctionParamCardinality(inlineFuncArg, srcLocator);
				
				result = evaluateFnMapforEach((XPathMap)arg0Obj, inlineFuncArg, xctxt);   
			}
			else {
				throw new javax.xml.transform.TransformerException("FORG0006: An XPath 3.1 map function 'for-each' has been called with its second argument "
                                                                                                                                       + "that is not a function item.", srcLocator);     
			}
		}
		else {
			throw new javax.xml.transform.TransformerException("FORG0006: An XPath 3.1 map function 'for-each' has been called with its second argument "
                                                                                                                                       + "that is not a function item.", srcLocator);               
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
		if (argNum != 2) {
		   reportWrongNumberArgs();
		}
	}

	/**
	 * Constructs and throws a WrongNumberArgException with the appropriate
	 * message for this function object.
	 *
	 * @throws WrongNumberArgsException
	 */
	protected void reportWrongNumberArgs() throws WrongNumberArgsException {
		throw new WrongNumberArgsException(XSLMessages.createXPATHMessage(
																	XPATHErrorResources.ER_TWO, null)); //"2"
	}

	public void fixupVariables(java.util.Vector vars, int globalsSize)
	{
		m_vars = (Vector)(vars.clone());
		m_globals_size = globalsSize; 
	}

	/**
	 * Verify the number of function parameters, that the inline function is allowed to 
	 * have for map:for-each function call.
	 */
	private void verifyInlineFunctionParamCardinality(XPathInlineFunction inlineFuncArg, SourceLocator srcLocator) throws 
																								javax.xml.transform.TransformerException {
		List<XPathInlineFunctionParameter> funcParamList = inlineFuncArg.getFuncParamList();
		if (funcParamList.size() != 2) {
			throw new javax.xml.transform.TransformerException("XPTY0004 : The supplied function map:for-each's function item has " + 
																			                                 funcParamList.size() 
																												+ " parameters. Expected 2.", srcLocator);   
		}
	}

	/**
	 * Evaluate map:for-each function and construct its result.
	 */
	private ResultSequence evaluateFnMapforEach(XPathMap xpathMap, XPathInlineFunction funcItem, XPathContext xctxt) 
					                                                                                     throws TransformerException {
		ResultSequence resultSeq = new ResultSequence();
		
		List<XPathInlineFunctionParameter> funcParamList = funcItem.getFuncParamList();
        QName funcParam1 = new QName((funcParamList.get(0)).getParamName());
        QName funcParam2 = new QName((funcParamList.get(1)).getParamName());				
        
        String funcBodyXPathExprStr = funcItem.getFuncBodyXPathExprStr();
        
        if (funcBodyXPathExprStr == null || "".equals(funcBodyXPathExprStr)) {
           return resultSeq;
        }
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        XPath inlineFnXpath = new XPath(funcBodyXPathExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
        
        XPath3ExpressionUtil.verifyXPathInlineFuncContextItemAccess(inlineFnXpath.getExpression(), funcBodyXPathExprStr, srcLocator);
		
		Map<XObject, XObject> nativeMap = xpathMap.getNativeMap();
		Set<Entry<XObject, XObject>> mapEntrySet = nativeMap.entrySet();
		
		Iterator<Entry<XObject, XObject>> iter = mapEntrySet.iterator();
		
		XPathContext xpathContextNew = new XPathContext(true);
        Map<QName, XObject> varDeclMap = xpathContextNew.getXPathVarMap();
        
        try {
        	while (iter.hasNext()) {
        		Entry<XObject, XObject> mapEntry = iter.next();
        		XObject key = mapEntry.getKey();
        		XObject value = mapEntry.getValue();

        		if (funcParam1 != null) {
        			varDeclMap.put(funcParam1, key);
        		}
        		if (funcParam2 != null) {
        			varDeclMap.put(funcParam2, value);
        		}

        		XObject xObj1 = inlineFnXpath.execute(xpathContextNew, DTM.NULL, null);
        		resultSeq.add(xObj1);
        	}
        }
        finally {
        	varDeclMap.clear();
        }

		return resultSeq;
	}
}
