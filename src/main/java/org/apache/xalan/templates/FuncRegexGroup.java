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
package org.apache.xalan.templates;

import java.util.Map;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.XPathContext;
import org.apache.xpath.functions.FunctionOneArg;
import org.apache.xpath.functions.RegexEvaluationSupport;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XString;
import org.apache.xpath.regex.Matcher;

import xml.xpath31.processor.types.XSNumericType;

/**
 * Implementation of an XSLT 3.0 function fn:regex-group.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncRegexGroup extends FunctionOneArg
{
    private static final long serialVersionUID = 2690898828342290061L;
    
    /**
     * Class constructor.
     */
    public FuncRegexGroup() {
 	   m_arity = new Short[] { 1 };
    }

    /**
     * Evaluate the function. The function must return a valid object.
     * 
     * @param xctxt The current execution context.
     * @return a valid XObject.
     *
     * @throws javax.xml.transform.TransformerException
     */
    public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException {
        
        XObject result = null;
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        /**
         * Check whether, function fn:regex-group is called within xsl:non-matching-substring
         * instruction, XPath pattern or xsl:function instruction. For these cases, function
         * fn:regex-group returns an empty sequence.
         */
        
        ExpressionNode exprNode = getExpressionOwner();
        
        while (exprNode != null) {
           if ((exprNode instanceof ElemNonMatchingSubstring) || (exprNode instanceof ElemFunction)) {
        	   result = new ResultSequence();
        	   
        	   return result;
           }
           else {
        	   exprNode = exprNode.exprGetParent(); 
           }
        }
        
        int regExGrpNumber = 0;
        
        if (m_arg0 != null) {
            XObject xObj0 = getFunctionArgEffectiveValue(m_arg0, xctxt);
            
            if (xObj0 instanceof XNumber) {
               xObj0 = XslTransformEvaluationHelper.getXNumberNormalizedValue((XNumber)xObj0);
            }
            
            if (xObj0 instanceof XNumber) {
               double dbl = ((XNumber)xObj0).num();
               
               if (dbl == (int)dbl) {
            	  regExGrpNumber = (int)dbl;  
               }
               else {
            	  throw new TransformerException("XPTY0004 : An XSL function 'regex-group' first argument should be "
                                                                                                                    + "with schema type integer.", srcLocator); 
               }
            }
            else if (xObj0 instanceof XSNumericType) {
               String str1 = ((XSNumericType)xObj0).stringValue();
               
               try {
            	  regExGrpNumber = Integer.valueOf(str1); 
               }
               catch (NumberFormatException ex) {
            	  throw new TransformerException("XPTY0004 : An XSL function 'regex-group' first argument should be "
                                                                                                                    + "with schema type integer.", srcLocator); 
               }
            }
            else {
            	throw new TransformerException("XPTY0004 : An XSL function 'regex-group' first argument should be "
            			                                                                                          + "with schema type integer.", srcLocator); 
            }
        }
        else {
            throw new TransformerException("XPST0017 : An XSL function 'regex-group' cannot be invoked without an argument.", srcLocator);    
        }
        
        Map<String, String> customDataMap = xctxt.getCustomDataMap();
        
        String strValue = customDataMap.get(ElemMatchingSubstring.STR_VALUE);
        String regex = customDataMap.get(ElemMatchingSubstring.REGEX);
        String regexFlags = customDataMap.get(ElemMatchingSubstring.REGEX_FLAGS);
        
        Matcher regexMatcher = RegexEvaluationSupport.compileAndExecute(RegexEvaluationSupport.transformRegexStrForSubtrOp(
                                                                                                                          regex), regexFlags, strValue);
        String regexGrpStr = null;
        
        if (regexMatcher.matches()) {
            try {
               regexGrpStr = regexMatcher.group(regExGrpNumber);
            }
            catch (IllegalStateException ex) {
               throw new TransformerException("XPDY0002 : An XSL function 'regex-group' evaluation resulted with a dynamic error.", srcLocator);     
            }
            catch (IndexOutOfBoundsException ex) {
                regexGrpStr = "";   
            }
        }
        else {
            regexGrpStr = "";
        }
        
        result = new XString(regexGrpStr);
       
        return result;
    }
  
}
