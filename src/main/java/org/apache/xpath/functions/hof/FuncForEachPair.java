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
package org.apache.xpath.functions.hof;

import java.util.List;
import java.util.Map;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.transformer.TransformerImpl;
import org.apache.xalan.xslt.util.FunctionUtil;
import org.apache.xalan.xslt.util.XslTransformData;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.utils.QName;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.compiler.FunctionTable;
import org.apache.xpath.compiler.Keywords;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathInlineFunctionParameter;
import org.apache.xpath.operations.Variable;
import org.apache.xpath.patterns.NodeTest;
import org.apache.xpath.util.XPath3ExpressionUtil;

/**
 * Implementation of XPath 3.1 function fn:for-each-pair.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncForEachPair extends XPathHigherOrderBuiltinFunction {

    private static final long serialVersionUID = 5864311267789581972L;
    
    /**
     * Class constructor.
     */
    public FuncForEachPair() {
 	   m_arity = new Short[] { 3 };
    }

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
        XObject evalResult = null;
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        XPathInlineFunction xpathInlineFunction = null;
        XPath3NamedFunctionReference xpathNamedFunctionReference = null;              
        ElemFunction elemFunction = null;
        
        TransformerImpl transformerImpl = null;
        
        if (m_arg2 instanceof Variable) {
           XObject arg2XObj = m_arg2.execute(xctxt);
           
           if (arg2XObj instanceof XPathInlineFunction) {
              xpathInlineFunction = (XPathInlineFunction)arg2XObj;
           }
           else if (arg2XObj instanceof XPath3NamedFunctionReference) {
        	  xpathNamedFunctionReference = (XPath3NamedFunctionReference)arg2XObj; 
           }
           else if (arg2XObj instanceof XMLNodeCursorImpl) {
        	   XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)arg2XObj;            	
        	   DTMCursorIterator dtmIter = xmlNodeCursorImpl.getContainedIter();
        	   transformerImpl = getTransformerImplFromXPathExpression((NodeTest)dtmIter);

        	   elemFunction = FunctionUtil.getElemFunctionFromNodeTestExpression((NodeTest)dtmIter, srcLocator);
           }
           else {
        	   throw new TransformerException("FORG0006 : An XPath 3.1 function 'for-each-pair' third argument is not a function.", srcLocator);  
           }
        }        
        else if (m_arg2 instanceof XPathInlineFunction) {
           xpathInlineFunction = (XPathInlineFunction)m_arg2;                                           
        }
        else if (m_arg2 instanceof XPath3NamedFunctionReference) {
           xpathNamedFunctionReference = (XPath3NamedFunctionReference)m_arg2;
        }
        else if (m_arg2 instanceof NodeTest) {
           transformerImpl = getTransformerImplFromXPathExpression(m_arg2);
            
           elemFunction = FunctionUtil.getElemFunctionFromNodeTestExpression((NodeTest)m_arg2, srcLocator);           
        }
        else {
           throw new TransformerException("FORG0006 : An XPath 3.1 function 'for-each-pair' third argument is not a function.", srcLocator);
        }
        
        ResultSequence inpSeq1 = constructSequenceFromXPathExpression(m_arg0, xctxt); 
        
        ResultSequence inpSeq2 = constructSequenceFromXPathExpression(m_arg1, xctxt);
        
        if (xpathInlineFunction != null) {
           evalResult = evaluateForEachPairInlineFunction(xpathInlineFunction, inpSeq1, inpSeq2, xctxt);
        }
        else if (xpathNamedFunctionReference != null) {
           XPath3NamedFunctionReference namedFuncRef = (XPath3NamedFunctionReference)xpathNamedFunctionReference;
           
           String funcNamespace = namedFuncRef.getFuncNamespace();
           String funcLocalName = namedFuncRef.getFuncLocalName();
           
           int funcArity = 0;           
           
           if ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(funcNamespace) && 
        		                                                                     (Keywords.FUNC_CONCAT_STRING).equals(funcLocalName)) {
        	   funcArity = namedFuncRef.getFnConcatRuntimeArity();
           }
           else {
        	   funcArity = namedFuncRef.getRuntimeArity(); 
           }
           
           FunctionTable funcTable = xctxt.getFunctionTable();
           
           Object funcIdObj = null;
           if ((funcNamespace == null) || (XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI.equals(funcNamespace))) {
        	   funcIdObj = funcTable.getFunctionIdForXSLBuiltinFunc(funcLocalName);
           }
           else if (XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI.equals(funcNamespace)) {
        	   funcIdObj = funcTable.getFunctionIdForXPathBuiltinMathFunc(funcLocalName);
           }
           else if (XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI.equals(funcNamespace)) {
        	   funcIdObj = funcTable.getFunctionIdForXPathBuiltinMapFunc(funcLocalName);
           }
           else if (XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI.equals(funcNamespace)) {
        	   funcIdObj = funcTable.getFunctionIdForXPathBuiltinArrayFunc(funcLocalName);
           }

           String funcExpandedName = null;
           
           if (funcNamespace != null) {
        	   funcExpandedName = "{" + funcNamespace + ":" + funcLocalName + "}#" + funcArity;
           }
           else {
        	   funcExpandedName = "{" + funcLocalName + "}#" + funcArity;
           }

           if (funcIdObj != null) {
        	   String funcIdStr = funcIdObj.toString();
        	   Function function = funcTable.getFunction(Integer.valueOf(funcIdStr));               
        	   try {
        		   evalResult = evaluateForEachPairNamedFuncReference(function, inpSeq1, inpSeq2, xctxt);
        	   } 
        	   catch (WrongNumberArgsException ex) {				 
        		   throw new TransformerException("XPTY0004 : Wrong number of arguments provided, during function call " 
        				                                                                                               + funcExpandedName + ".", srcLocator);
        	   }               
           }
           else if (namedFuncRef.getXslStylesheetFunction() != null) {
        	   elemFunction = namedFuncRef.getXslStylesheetFunction();
        	   
        	   StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
        	   transformerImpl = stylesheetRoot.getTransformerImpl();
        	   
        	   evalResult = evaluateFnForEachPair(elemFunction, inpSeq1, inpSeq2, transformerImpl, xctxt); 
           }
        }
        else if ((elemFunction != null) && (transformerImpl != null)) {
           evalResult = evaluateFnForEachPair(elemFunction, inpSeq1, inpSeq2, transformerImpl, xctxt); 
        }
        
        return evalResult;
    }

	/**
     * Method definition to evaluate function call fn:for-each-pair.
     * 
     * @param inlineFunc     An XPath compiled inline function definition definition
     * @param inpSeq1        A first sequence of values     
     * @param inpSeq2        A second sequence of values
     * @param xctxt          An XPath expression context object
     * 
     * @return               Result of evaluation of function call fn:for-each-pair   
     * 
     * @throws javax.xml.transform.TransformerException
     */
    private ResultSequence evaluateForEachPairInlineFunction(XPathInlineFunction inlineFunc, ResultSequence inpSeq1, 
    		                                                 ResultSequence inpSeq2, XPathContext xctxt) 
                                                                                                      throws javax.xml.transform.TransformerException {        
        ResultSequence resultSeq = new ResultSequence();
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        int contextNode = xctxt.getContextNode();
        
        String inlineFnXPathStr = inlineFunc.getFuncBodyXPathExprStr();
        List<XPathInlineFunctionParameter> funcParamList = inlineFunc.getFuncParamList();
        
        if (funcParamList.size() == 2) {                           
            String funcItemFirstArgName = (funcParamList.get(0)).getParamName();
            String funcItemSecondArgName = (funcParamList.get(1)).getParamName();
            
            List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
            
            if (prefixTable != null) {
               inlineFnXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(
                                                                                      inlineFnXPathStr, prefixTable);
            }
            
            XPath inlineFuncXPath = new XPath(inlineFnXPathStr, srcLocator, xctxt.getNamespaceContext(), 
                                                                                            XPath.SELECT, null);
            
            XPath3ExpressionUtil.verifyXPathInlineFuncContextItemAccess(inlineFuncXPath.getExpression(), inlineFnXPathStr, srcLocator);
            
            int inpEffectiveIterationSize = 0;        
            if (inpSeq1.size() <= inpSeq2.size()) {
               inpEffectiveIterationSize = inpSeq1.size();    
            }
            else {
               inpEffectiveIterationSize = inpSeq2.size(); 
            }
            
            for (int idx = 0; idx < inpEffectiveIterationSize; idx++) {
               Map<QName, XObject> inlineFunctionVarMap = xctxt.getXPathVarMap();
               
               inlineFunctionVarMap.put(new QName(funcItemFirstArgName), inpSeq1.item(idx));
               inlineFunctionVarMap.put(new QName(funcItemSecondArgName), inpSeq2.item(idx));
                
               XObject iterResultVal = inlineFuncXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
               resultSeq.add(iterResultVal);
                
               // Reset the function item argument variables
               inlineFunctionVarMap.put(new QName(funcItemFirstArgName), null);
               inlineFunctionVarMap.put(new QName(funcItemSecondArgName), null);
            }
        }
        else {
        	throw new TransformerException("XPTY0004 : An XPath 3.1 function 'for-each-pair' third argument, is a "
        			                                                                                        + "function specifying " + funcParamList.size() + " "
                                                                                                            + "parameters. Expected 2.", srcLocator);
        }
        
        return resultSeq;
    }
    
    /**
     * Method definition, to evaluate function call fn:for-each-pair.
     * 
     * @param function								An XPath compiled built-in function definition
     * @param inpSeq1								A first sequence of values
     * @param inpSeq2								A second sequence of values
     * @param xctxt									An XPath expression context object
     * @return										Result of evaluation of function call fn:for-each-pair 
     * @throws WrongNumberArgsException
     * @throws TransformerException
     */
	private ResultSequence evaluateForEachPairNamedFuncReference(Function function, ResultSequence inpSeq1, 
			                                                     ResultSequence inpSeq2, XPathContext xctxt) 
			                                            		                                    throws WrongNumberArgsException, TransformerException {
		ResultSequence resultSeq = new ResultSequence();
		
		for (int idx = 0; idx < inpSeq1.size(); idx++) {
			XObject arg0 = inpSeq1.item(idx);
			XObject arg1 = inpSeq2.item(idx);
			
			function.setArg(arg0, 0);
			function.setArg(arg1, 1);
			
			XObject funcResult = function.execute(xctxt);
			
			resultSeq.add(funcResult);
		}
		
		return resultSeq; 
	}
	
	/**
	 * Method definition to evaluate function call fn:for-each-pair.
	 * 
	 * @param elemFunction							  An XSL stylesheet function reference
	 * @param inpSeq1								  A first sequence of values 
	 * @param inpSeq2								  A second sequence of values 
	 * @param transformerImpl						  An XSL TransformerImpl object instance
	 * @param xctxt                                   An XPath expression context object
	 * @return                                        Result of evaluation of function call fn:for-each-pair
	 * @throws TransformerException
	 */
	private XObject evaluateFnForEachPair(ElemFunction elemFunction, ResultSequence inpSeq1, ResultSequence inpSeq2,
										  TransformerImpl transformerImpl, XPathContext xctxt) throws TransformerException {
		
		ResultSequence resultSeq = new ResultSequence();
		
		for (int idx = 0; idx < inpSeq1.size(); idx++) {
			XObject arg0 = inpSeq1.item(idx);
			XObject arg1 = inpSeq2.item(idx);
			
			ResultSequence argSeq = new ResultSequence();
			argSeq.add(arg0);
			argSeq.add(arg1);
			
			XObject funcResult = elemFunction.evaluateXslFunction(transformerImpl, argSeq);
			
			resultSeq.add(funcResult);
		}
		
		return resultSeq;
	}

}
