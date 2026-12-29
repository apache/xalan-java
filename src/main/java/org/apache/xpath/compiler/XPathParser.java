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
package org.apache.xpath.compiler;

import java.io.StringReader;
import java.math.BigDecimal;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.transform.ErrorListener;
import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemAnalyzeString;
import org.apache.xalan.templates.ElemApplyTemplates;
import org.apache.xalan.templates.ElemAssert;
import org.apache.xalan.templates.ElemAttribute;
import org.apache.xalan.templates.ElemCallTemplate;
import org.apache.xalan.templates.ElemCatch;
import org.apache.xalan.templates.ElemChoose;
import org.apache.xalan.templates.ElemComment;
import org.apache.xalan.templates.ElemCopy;
import org.apache.xalan.templates.ElemCopyOf;
import org.apache.xalan.templates.ElemElement;
import org.apache.xalan.templates.ElemForEach;
import org.apache.xalan.templates.ElemForEachGroup;
import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemIf;
import org.apache.xalan.templates.ElemIterate;
import org.apache.xalan.templates.ElemLiteralResult;
import org.apache.xalan.templates.ElemMap;
import org.apache.xalan.templates.ElemMapEntry;
import org.apache.xalan.templates.ElemMatchingSubstring;
import org.apache.xalan.templates.ElemMessage;
import org.apache.xalan.templates.ElemNamespace;
import org.apache.xalan.templates.ElemNextMatch;
import org.apache.xalan.templates.ElemNonMatchingSubstring;
import org.apache.xalan.templates.ElemNumber;
import org.apache.xalan.templates.ElemOtherwise;
import org.apache.xalan.templates.ElemPI;
import org.apache.xalan.templates.ElemPerformSort;
import org.apache.xalan.templates.ElemSequence;
import org.apache.xalan.templates.ElemTemplate;
import org.apache.xalan.templates.ElemTemplateElement;
import org.apache.xalan.templates.ElemText;
import org.apache.xalan.templates.ElemTextLiteral;
import org.apache.xalan.templates.ElemTry;
import org.apache.xalan.templates.ElemValueOf;
import org.apache.xalan.templates.ElemVariable;
import org.apache.xalan.templates.ElemWhen;
import org.apache.xalan.templates.ElemWithParam;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.xslt.util.RegexMatchInfo;
import org.apache.xalan.xslt.util.StringUtil;
import org.apache.xalan.xslt.util.XPath3RegexUtil;
import org.apache.xalan.xslt.util.XslTransformData;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xerces.dom.DOMInputImpl;
import org.apache.xerces.impl.xs.XSLoaderImpl;
import org.apache.xerces.xs.XSModel;
import org.apache.xerces.xs.XSTypeDefinition;
import org.apache.xml.utils.ObjectVector;
import org.apache.xml.utils.PrefixResolver;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.composite.XPath3IdentityExpr;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.composite.XPath3StepExpr;
import org.apache.xpath.composite.XPathArrayComparison;
import org.apache.xpath.composite.XPathArrayConstructor;
import org.apache.xpath.composite.XPathBuiltInNodeKindExpr;
import org.apache.xpath.composite.XPathContextItemWithPredicate;
import org.apache.xpath.composite.XPathExprFuncCallExtendedArg;
import org.apache.xpath.composite.XPathExprFunctionCallSuffix;
import org.apache.xpath.composite.XPathExprFunctionSuffix;
import org.apache.xpath.composite.XPathExprSingleComparison;
import org.apache.xpath.composite.XPathForAndQuantifiedExprVarBinding;
import org.apache.xpath.composite.XPathForExpr;
import org.apache.xpath.composite.XPathFuncArgFuncCallWithPredicate;
import org.apache.xpath.composite.XPathFunctionCall2;
import org.apache.xpath.composite.XPathIfExpr;
import org.apache.xpath.composite.XPathLetExpr;
import org.apache.xpath.composite.XPathLetExprVarBinding;
import org.apache.xpath.composite.XPathLiteralWithPredicate;
import org.apache.xpath.composite.XPathMapConstructor;
import org.apache.xpath.composite.XPathQuantifiedExpr;
import org.apache.xpath.composite.XPathSequenceBinaryOpExpr;
import org.apache.xpath.composite.XPathSequenceConstructor;
import org.apache.xpath.composite.XPathSequenceIndexExpr;
import org.apache.xpath.composite.XPathSequenceType;
import org.apache.xpath.composite.XPathSequenceTypeArrayTest;
import org.apache.xpath.composite.XPathSequenceTypeExpr;
import org.apache.xpath.composite.XPathSequenceTypeFunctionTest;
import org.apache.xpath.composite.XPathSequenceTypeKindTest;
import org.apache.xpath.composite.XPathSequenceTypeMapTest;
import org.apache.xpath.composite.XPathSequenceTypeSupport;
import org.apache.xpath.domapi.XPathStylesheetDOM3Exception;
import org.apache.xpath.functions.FuncArgPlaceholder;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.XPathDynamicFunctionCall;
import org.apache.xpath.functions.XSL3FunctionService;
import org.apache.xpath.functions.XSLFunctionBuilder;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathInlineFunctionParameter;
import org.apache.xpath.objects.XString;
import org.apache.xpath.res.XPATHErrorResources;
import org.w3c.dom.DOMConfiguration;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSSerializer;

import xml.xpath31.processor.types.XSDecimal;
import xml.xpath31.processor.types.XSDouble;
import xml.xpath31.processor.types.XSInteger;

/**
 * Tokenizes and parses XPath expressions.
 * 
 * Ref: https://www.w3.org/TR/xpath-31/
 *      (please also refer to section 'A XPath 3.1 Grammar', within
 *       XPath 3.1 spec)
 * 
 * @author Scott Boag <scott_boag@us.ibm.com>
 * @author Myriam Midy <mmidy@apache.org>
 * @author Joseph Kesselman <keshlam@alum.mit.edu>, Ilene Seelemann, Yash Talwar, 
 *         Henry Zongaro <zongaro@ca.ibm.com>, Christine Li <jycli@apache.org>
 *         
 * @author Mukul Gandhi <mukulg@apache.org>
 *         (XPath 3.1 specific changes, to this class)
 * 
 * @xsl.usage general
 */
public class XPathParser
{

  /**
   * The XPath to be processed.
   */
  private XPathOpMap m_ops;

  /**
   * The next token in the pattern.
   */
  transient String m_token;

  /**
   * The first char in m_token, the theory being that this
   * is an optimization because we won't have to do charAt(0) as
   * often.
   */
  transient char m_tokenChar = 0;

  /**
   * The position in the token queue is tracked by m_queueMark.
   */
  int m_queueMark = 0;
  
  private static final String CONTINUE_AFTER_FATAL_ERROR = "CONTINUE_AFTER_FATAL_ERROR";

  /**
   * Results from checking FilterExpr syntax.
   */
  protected final static int FILTER_MATCH_FAILED     = 0;
  protected final static int FILTER_MATCH_PRIMARY    = 1;
  protected final static int FILTER_MATCH_PREDICATES = 2;
  
  /**
   * With XPath parse for certain expressions, we use this constant string 
   * array to make parse decisions. The elements of this array are certain 
   * XPath language key words and symbols that need this support.
   */
  private static final String[] XPATH_KEYWORD_ARR = new String[] 
                                                     { Keywords.DIV, Keywords.OR, Keywords.AND, Keywords.MOD, Keywords.TO, 
                                                      Keywords.VC_EQ, Keywords.VC_NE, Keywords.VC_LT, Keywords.VC_GT, Keywords.VC_LE, Keywords.VC_GE, 
                                                      Keywords.FOR, "in", Keywords.RETURN, Keywords.IF, Keywords.THEN, 
                                                      Keywords.ELSE, Keywords.SOME, Keywords.EVERY, Keywords.SATISFIES, 
                                                      Keywords.LET, ":=", Keywords.MINUS, Keywords.STR_CONCAT, Keywords.XPATH_ARROW_OP, Keywords.INSTANCE, 
                                                      Keywords.OF, Keywords.AS, Keywords.IDIV, Keywords.UNION, Keywords.INTERSECT, Keywords.EXCEPT, Keywords.TREAT };
  
  /**
   * When an XPath expression is () (i.e, representing an xdm empty sequence),
   * we translate that within this XPath parser implementation, to an XPath
   * range "to" expression using this class field (this equivalently produces
   * an xdm empty sequence).
   */
  public static final String XPATH_EXPR_STR_EMPTY_SEQUENCE = "1 to 0";
  
  private static final List<String> XPATH_KEYWORD_LIST = Arrays.asList(XPATH_KEYWORD_ARR);
  
  private boolean m_dynamicFunctionCallArgumentMarker = false;
  
  private boolean m_isXPathPredicateParsingActive = false;
  
  private boolean m_isXPathExprBeginParse = false;
  
  private boolean m_isSequenceTypeXPathExpr = false;
  
  static Stack<XPathInlineFunction> m_xpath_inlineFuncStack = new Stack<XPathInlineFunction>();
    
  static int m_xpathDynFuncCallProcessedCount = 0;
  static List<XPathDynamicFunctionCall> m_xpathDynamicFunctionCallList = new ArrayList<XPathDynamicFunctionCall>();  
  
  static List<XPathForExpr> m_forExprList = new ArrayList<XPathForExpr>();
  
  static Stack<XPathLetExpr> m_letExprStack = new Stack<XPathLetExpr>();
  
  static XPathQuantifiedExpr m_quantifiedExpr = null;
  
  static XPathIfExpr m_ifExpr = null;
  
  static XPathSequenceConstructor m_xpathSequenceConstructor = null;
  
  static XPathSequenceConstructor m_xpathSequenceConstructor2 = null;
  
  static XPathArrayConstructor m_xpathArrayConstructor = null;
  
  /**
   * Class definition, to support implementation of literal array 
   * as, XPath function call argument.
   */
  static class XPathArrayConsFuncArgs {	 
	  
	 public List<Boolean> isFuncArgUsedArr = new ArrayList<Boolean>();
	 
	 public List<XPathArrayConstructor> arrayFuncArgList = new ArrayList<XPathArrayConstructor>();

	 public List<Boolean> getIsFuncArgUsedArr() {
		return isFuncArgUsedArr;
	 }

	 public void setIsFuncArgUsedArr(List<Boolean> isArgUsedArr) {
		this.isFuncArgUsedArr = isArgUsedArr;
	 }

	 public List<XPathArrayConstructor> getArrayFuncArgList() {
		return arrayFuncArgList;
	 }

	 public void setArrayFuncArgList(List<XPathArrayConstructor> arrayFuncArgList) {
		this.arrayFuncArgList = arrayFuncArgList;
	 } 
  }
  
  static XPathArrayConsFuncArgs m_xpathArrayConsFuncArgs = null;
  
  /**
   * Class definition, to support implementation of literal sequence 
   * as, XPath function call argument.
   */
  static class XPathSequenceConsFuncArgs {	 
	  
	 public List<Boolean> isFuncArgUsedList = new ArrayList<Boolean>();
	 
	 public List<XPathSequenceConstructor> seqFuncArgList = new ArrayList<XPathSequenceConstructor>();

	 public List<Boolean> getIsFuncArgUsedList() {
		return isFuncArgUsedList;
	 }

	 public void setIsFuncArgUsedList(List<Boolean> isArgUsedList) {
		this.isFuncArgUsedList = isArgUsedList;
	 }

	 public List<XPathSequenceConstructor> getSeqFuncArgList() {
		return seqFuncArgList;
	 }

	 public void setSeqFuncArgList(List<XPathSequenceConstructor> seqFuncArgList) {
		this.seqFuncArgList = seqFuncArgList;
	 } 
  }
  
  static XPathSequenceConsFuncArgs m_xpathSequenceConsFuncArgs = null;
  
  static XPathMapConstructor m_xpathMapConstructor = null;
  
  static XPathSequenceTypeExpr m_xpathSequenceTypeExpr = null;
  
  static XPath3NamedFunctionReference m_xpathNamedFunctionReference = null;
  
  static XPathExprFunctionCallSuffix m_xpathExprWithFuncCallSuffix = null;
  
  static XPathContextItemWithPredicate m_xpathContextItemWithPredicate = null;
  
  static XPathExprFuncCallExtendedArg m_xpathExprFuncCallExtendedArg = null;
  
  static XPathArrayComparison m_xpathArrayComparison = null;
  
  static XPathExprSingleComparison m_xpath3ExprSingleComparison = null;    
  
  static List<FuncArgPlaceholder> m_funcArgPlaceHolderList = new ArrayList<FuncArgPlaceholder>();
  
  static XPathBuiltInNodeKindExpr m_xpathBuiltInNodeKindExpr = null;
  
  static XPathFunctionCall2 m_xpathFunctionCall2 = null;
  
  static XPathSequenceBinaryOpExpr m_sequenceBinaryOpExpr = null;
  
  static XPathSequenceIndexExpr m_sequenceIndexExpr = null;
  
  static String m_xpath_or_expr_lstr = null;
  static String m_xpath_or_expr_rstr = null;
  
  static String m_xpath_union_lstr = null;
  static String m_xpath_union_rstr = null;
  
  static String m_xpath_intersect_lstr = null;
  static String m_xpath_intersect_rstr = null;
  
  static String m_xpath_except_lstr = null;
  static String m_xpath_except_rstr = null;
  
  static String m_xpath_op_lstr = null;
  static String m_xpath_op_rstr = null;
  static String m_xpath_op_name_str = null;
  
  static XPathFuncArgFuncCallWithPredicate m_xpathFuncArgFuncCallWithPredicate = null;
  static XPathLiteralWithPredicate m_xpathLiteralWithPredicate = null;
  
  static List<XPath3IdentityExpr> m_xpathIdentityExprList = new ArrayList<XPath3IdentityExpr>();
  
  static String m_xpath_arrow_left_str = null;
  static String m_xpath_arrow_right_str = null;
  
  static XPath3StepExpr m_xpath3_step_expr = null;
  
  static List<String> m_unary_lookup_list = new ArrayList<String>();
  
  private String m_arrowOpRemainingXPathExprStr = null;    
  
  private XPathExprFunctionSuffix m_xpathExprFunctionSuffix = null;    
  
  private boolean m_isFunctionArgumentParse;
  
  private static XSL3FunctionService xslFunctionService = XSLFunctionBuilder.getXSLFunctionService();
  
  private static final String STRING_CLASSCAST_ERROR_MESSAGE = "org.apache.xpath.objects.XString cannot be cast to java.lang.String";
  
  private boolean m_isParseSequenceTypeExprWithUserDefinedType = false;
  
  private boolean m_isSequenceOperand = false;
  
  private String m_xpathDefaultNamespace = null;
  
  private boolean m_op_group_parse = false;
  
  private String m_xpath_func_name = null;
  private String m_xpath_func_namespace = null;
  
  /**
   * This is used to, replace <xsl:template match="$x/abc"> to equivalent
   * XSLT template like <xsl:template match="/root/abc">, where there's
   * a variable declaration like <xsl:variable name="x" select="/root"/>.
   */
  private String m_xpath_new_pattern_str = null;
  
  private boolean m_is_xpath_literal_curly_array = false;
  
  /**
   * The parser constructor.
   */
  public XPathParser(ErrorListener errorListener, javax.xml.transform.SourceLocator sourceLocator)
  {
    m_errorListener = errorListener;
    m_sourceLocator = sourceLocator;
  }

  /**
   * The prefix resolver to map prefixes to namespaces in the OpMap.
   */
  PrefixResolver m_namespaceContext;

  
  /**
   * Given an string, init an XPath object for selections, in order 
   * that a parse doesn't have to be done each time the expression 
   * is evaluated.
   * 
   * @param compiler 					  An XPath compiler object instance
   * @param expression                    A string value conforming to the XPath grammar
   * @param namespaceContext              An object instance that is able to resolve prefixes 
   *                                      within the XPath, to XML namespaces.
   * @param isSequenceTypeXPathExpr       When this method is called, with this parameter
   *                                      set to boolean value 'true', then an XPath parser object 
   *                                      instance, instantiated from this class shall parse the XPath
   *                                      expression string assuming that it represents an XPath
   *                                      sequence type expression (for e.g, as a value of "as" 
   *                                      attribute of xsl:variable instruction).                                
   *
   * @throws javax.xml.transform.TransformerException
   */
  public void initXPath(Compiler compiler, String expression, PrefixResolver namespaceContext, 
		                                                                  boolean isSequenceTypeXPathExpr) throws javax.xml.transform.TransformerException
  {

    m_ops = compiler;
    m_namespaceContext = namespaceContext;
    m_functionTable = compiler.getFunctionTable();
    
    m_isSequenceTypeXPathExpr = isSequenceTypeXPathExpr;    
    
    m_xpathArrayConsFuncArgs = new XPathArrayConsFuncArgs();
    
    m_xpathSequenceConsFuncArgs = new XPathSequenceConsFuncArgs();
    
    m_xpathIdentityExprList.clear();
    
    m_expression = expression;

    Lexer lexer = new Lexer(compiler, namespaceContext, this);    
    lexer.setSourceLocator(m_sourceLocator);
    
    expression = normalizeXPathExprStr(expression);
    
    lexer.tokenize(expression);
    
    if (lexer.isNsBindingRequired() && !lexer.isNsBound()) {
       String nsUnboundPrefix = lexer.getNsUnboundPrefix();
       
       if ((nsUnboundPrefix != null) && !"".equals(nsUnboundPrefix) && !"http".equals(nsUnboundPrefix)) {
    	  if (nsUnboundPrefix.startsWith("%a1_")) {
    		 error(XPATHErrorResources.ER_FUNC_ANNOTATION, new Object[]{});
    	  }
    	  else { 
             error(XPATHErrorResources.ER_NS_BINDING, new Object[]{ nsUnboundPrefix });
    	  }
       }
    }

    m_ops.setOp(0, OpCodes.OP_XPATH);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);
        	
	try {

      nextToken();
      
      m_isXPathExprBeginParse = true;
      
      m_arrowOpRemainingXPathExprStr = null;
      
      Expr();

      if (m_token != null)
      {    	
    	// Retry XPath expression parse once again by parenthesizing the 
    	// original XPath expression.
    	
        boolean isTrySecondTime = true;
        
        String newExpression = null;
        
        if (!(expression.startsWith("(") && expression.endsWith(")"))) {
        	String[] strArr = expression.split(",");
        	
        	if (strArr.length > 1) {
        	   boolean isXPathExprStrHasBalancedParens = true;
        	   
        	   for (int idx = 0; idx < strArr.length; idx++) {
        		  String str1 = strArr[idx];
        		  
        		  if (!StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
        			  isXPathExprStrHasBalancedParens = false; 
        		  }
        	   }
        	           	   
        	   if (isXPathExprStrHasBalancedParens || tokenIs(',')) {
        		   /**
        		    * We check for the token string "," as well, since
        		    * an XPath parse might have finished without completing
        		    * parse of all sequence items if that was an XPath literal
        		    * sequence constructor parse.
        		    */
        		   newExpression = "(" + expression + ")"; 
        	   }
        	}
        }
  	
        if (newExpression != null) {
        	(m_ops.m_tokenQueue).removeAllElements();    	
        	
        	lexer = new Lexer(compiler, namespaceContext, this);
        	lexer.setSourceLocator(m_sourceLocator);
        	
        	lexer.tokenize(newExpression);

        	m_ops.setOp(0,OpCodes.OP_XPATH);
        	m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);                

        	try {
        		nextToken();

        		m_isXPathExprBeginParse = true;

        		Expr();

        		if (m_token != null)
        		{            	
        			String extraTokens = "";

        			while (m_token != null)
        			{
        				extraTokens += "'" + m_token + "'";

        				nextToken();

        				if (m_token != null)
        					extraTokens += ", ";
        			}

        			error(XPATHErrorResources.ER_EXTRA_ILLEGAL_TOKENS,
        														   new Object[]{ extraTokens });
        		}
        	}
        	catch (org.apache.xpath.XPathProcessorException e)
        	{
        		if (CONTINUE_AFTER_FATAL_ERROR.equals(e.getMessage()))
        		{
        			initXPath(compiler, "/..",  namespaceContext, false);
        		}
        		else
        			throw e;
        	}
        }
        
        String extraTokens = "";

        while (m_token != null)
        {
          extraTokens += "'" + m_token + "'";

          nextToken();

          if (m_token != null)
            extraTokens += ", ";
        }

        if (!isTrySecondTime) {
	        error(XPATHErrorResources.ER_EXTRA_ILLEGAL_TOKENS,
	                                                       new Object[]{ extraTokens });
        }
      }

    } 
    catch (org.apache.xpath.XPathProcessorException e)
    {      
	  if (CONTINUE_AFTER_FATAL_ERROR.equals(e.getMessage()))
	  {
		 initXPath(compiler, "/..",  namespaceContext, false);
	  }
	  else
		 throw e;
    }

    compiler.shrink();
  }
  
  
  /**
   * Given an string, init an XPath object for selections, in order 
   * that a parse doesn't have to be done each time the expression 
   * is evaluated.
   * 
   * @param compiler 					  An XPath compiler object instance
   * @param expression                    A string value conforming to the XPath grammar
   * @param namespaceContext              An object instance that is able to resolve prefixes 
   *                                      within the XPath, to XML namespaces.
   * @param isSequenceTypeXPathExpr       When this method is called, with this parameter
   *                                      set to boolean value 'true', then an XPath parser object 
   *                                      instance, instantiated from this class shall parse the XPath
   *                                      expression string assuming that it represents an XPath
   *                                      sequence type expression (for e.g, as a value of "as" 
   *                                      attribute of xsl:variable instruction).
   * @param xpathDefaultNs                An XML default namespace if, available from within 
   *                                      an XSL stylesheet.                                 
   *
   * @throws javax.xml.transform.TransformerException
   */
  public void initXPath(Compiler compiler, String expression, PrefixResolver namespaceContext, 
		                                   boolean isSequenceTypeXPathExpr, String xpathDefaultNs) throws javax.xml.transform.TransformerException
  {
	  m_xpathDefaultNamespace = xpathDefaultNs;
	  
	  initXPath(compiler, expression, namespaceContext, isSequenceTypeXPathExpr);	  	  
  }

  /**
   * Given an string, init an XPath object for pattern matches,
   * in order that a parse doesn't have to be done each time 
   * the expression is evaluated.
   * 
   * @param compiler 							The XPath object to be initialized
   * @param expression 							An XPath expression string
   * @param namespaceContext 					An object that is able to resolve prefixes in
   *                                            the XPath to namespaces.
   *
   * @throws javax.xml.transform.TransformerException
   */
  public void initMatchPattern(
          Compiler compiler, String expression, PrefixResolver namespaceContext)
            throws javax.xml.transform.TransformerException
  {

    m_ops = compiler;
    m_namespaceContext = namespaceContext;
    m_functionTable = compiler.getFunctionTable();
    
    expression = expression.trim();
    
    m_expression = expression;

    Lexer lexer = new Lexer(compiler, namespaceContext, this);
    lexer.setSourceLocator(m_sourceLocator);
    
    lexer.setIsMatchPattern(true);
    
    expression = replaceXPathExprStrNs(expression);

    lexer.tokenize(expression);

    m_ops.setOp(0, OpCodes.OP_MATCHPATTERN);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);

    nextToken();    
    
    Pattern();
    
    if (m_xpath_new_pattern_str != null) {
    	(m_ops.m_tokenQueue).removeAllElements();
    	lexer = new Lexer(compiler, namespaceContext, this);
    	lexer.setSourceLocator(m_sourceLocator);

    	lexer.setIsMatchPattern(true);

    	lexer.tokenize(m_xpath_new_pattern_str);

    	m_ops.setOp(0, OpCodes.OP_MATCHPATTERN);
    	m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);

    	nextToken();    
    	
    	Pattern();
    	
    	if (m_token != null) {    		    		
    		(m_ops.m_tokenQueue).removeAllElements();
    		lexer = new Lexer(compiler, namespaceContext, this);
    		lexer.setSourceLocator(m_sourceLocator);

    		lexer.setIsMatchPattern(true);
    		
    		boolean check1 = false;
            
    		if (m_xpath_new_pattern_str.contains("$")) {
               check1 = true;
            }
            
    		lexer.tokenize(m_xpath_new_pattern_str);
    		
    		m_xpath_new_pattern_str = null;

    		m_ops.setOp(0, OpCodes.OP_MATCHPATTERN);
    		m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);

    		nextToken();    
    		
    		Pattern();
    		
    		boolean check2 = false;
            
    		if (m_xpath_new_pattern_str != null) {
               check2 = true;
            }
            
            if (check1 && check2) {
            	throw new javax.xml.transform.TransformerException("XTSE0340 : Within an XSLT pattern, a variable reference is allowed only "
            			                                                                                                   + "within the first step of a path. "
            			                                                                                                   + "Unable to XPath parse, the pattern " + expression + ".", m_sourceLocator);
            }
        }
    }

    if (m_token != null)
    {
      String extraTokens = "";

      while (m_token != null)
      {
        extraTokens += "'" + m_token + "'";

        nextToken();

        if (m_token != null)
          extraTokens += ", ";
      }

      error(XPATHErrorResources.ER_EXTRA_ILLEGAL_TOKENS,
                                                     new Object[]{ extraTokens });
    }

    m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH)+1);

    m_ops.shrink();
  }
  
  /**
   * Given an string, init an XPath object for pattern matches,
   * in order that a parse doesn't have to be done each time 
   * the expression is evaluated.
   * 
   * @param compiler                            The XPath object to be initialized
   * @param expression                          An XPath expression string
   * @param namespaceContext                    An object that is able to resolve prefixes in
   *                                            the XPath to namespaces.
   * @param xpathDefaultNs                      Non-null value of XSL transformation 
   *                                            xpath-default-namespace.
   *
   * @throws javax.xml.transform.TransformerException
   */
  public void initMatchPattern(Compiler compiler, String expression, PrefixResolver namespaceContext,
			                                                                     String xpathDefaultNs) throws javax.xml.transform.TransformerException {
	  m_ops = compiler;
	  m_namespaceContext = namespaceContext;
	  m_xpathDefaultNamespace = xpathDefaultNs;
	  
	  expression = expression.trim();
	  
	  m_expression = expression;
	  	  
	  m_functionTable = compiler.getFunctionTable();

	  Lexer lexer = new Lexer(compiler, namespaceContext, this);
	  lexer.setSourceLocator(m_sourceLocator);
	  
	  lexer.setIsMatchPattern(true);
	  
	  expression = replaceXPathExprStrNs(expression);

	  lexer.tokenize(expression);

	  m_ops.setOp(0, OpCodes.OP_MATCHPATTERN);
	  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, 2);

	  nextToken();
	  
	  Pattern();
	  
	  if ((m_xpathDefaultNamespace != null) && (m_expression.startsWith("/")) && (m_queueMark == 2)) {
		  nextToken();
		  nextToken();
		  nextToken();
	  }

	  if (m_token != null)
	  {
		  String extraTokens = "";

		  while (m_token != null)
		  {
			  extraTokens += "'" + m_token + "'";

			  nextToken();

			  if (m_token != null)
				  extraTokens += ", ";
		  }

		  error(XPATHErrorResources.ER_EXTRA_ILLEGAL_TOKENS,
				                                         new Object[]{ extraTokens });
	  }

	  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
	  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH)+1);

	  m_ops.shrink();		
  }

  /** 
   * The error listener where syntax errors are to be sent.
   */
  private ErrorListener m_errorListener;
  
  /** 
   * The source location of the XPath. 
   */
  javax.xml.transform.SourceLocator m_sourceLocator;
  
  /** 
   * The table contains build-in functions and customized functions. 
   */
  private static FunctionTable m_functionTable; 
  
  /**
   * An XPath expression string.
   */
  private String m_expression;

  /**
   * Allow an application to register an error event handler, where syntax 
   * errors will be sent.  If the error listener is not set, syntax errors 
   * will be sent to System.err.
   * 
   * @param handler Reference to error listener where syntax errors will be 
   *                sent.
   */
  public void setErrorHandler(ErrorListener handler)
  {
    m_errorListener = handler;
  }

  /**
   * Return the current error listener.
   *
   * @return The error listener, which should not normally be null, but may be.
   */
  public ErrorListener getErrorListener()
  {
    return m_errorListener;
  }

  /**
   * Check whether m_token matches the target string. 
   *
   * @param s A string reference or null.
   *
   * @return If m_token is null, returns false (or true if s is also null), or 
   * return true if the current token matches the string, else false.
   */
  final boolean tokenIs(String s)
  {
    return (m_token != null) ? (m_token.equals(s)) : (s == null);
  }

  /**
   * Check whether m_tokenChar==c. 
   *
   * @param c A character to be tested.
   *
   * @return If m_token is null, returns false, or return true if c matches 
   *         the current token.
   */
  final boolean tokenIs(char c)
  {
    return (m_token != null) ? (m_tokenChar == c) : false;
  }

  /**
   * Look ahead of the current token in order to
   * make a branching decision.
   *
   * @param c the character to be tested for.
   * @param n number of tokens to look ahead.  Must be
   * greater than 1.
   *
   * @return true if the next token matches the character argument.
   */
  final boolean lookahead(char c, int n)
  {

    int pos = (m_queueMark + n);
    boolean b;

    if ((pos <= m_ops.getTokenQueueSize()) && (pos > 0)
            && (m_ops.getTokenQueueSize() != 0))
    {
      String tok = ((String) m_ops.m_tokenQueue.elementAt(pos - 1));

      b = (tok.length() == 1) ? (tok.charAt(0) == c) : false;
    }
    else
    {
      b = false;
    }

    return b;
  }

  /**
   * Look ahead of the current token in order to
   * make a branching decision.
   * 
   * @param s the string to compare it to.
   * @param n number of tokens to lookahead.  Must be
   * greater than 1.
   *
   * @return true if the token behind the current token matches the string 
   *         argument.
   */
  private final boolean lookahead(String s, int n)
  {

    boolean isToken;

    if ((m_queueMark + n) <= m_ops.getTokenQueueSize())
    {
      String lookahead = (String) m_ops.m_tokenQueue.elementAt(m_queueMark + (n - 1));

      isToken = (lookahead != null) ? lookahead.equals(s) : (s == null);
    }
    else
    {
      isToken = (null == s);
    }

    return isToken;
  }

  /**
   * Retrieve the next token from the command and
   * store it in m_token string.
   */
  private final void nextToken()
  {

	  if (m_queueMark < m_ops.getTokenQueueSize())
	  {
		  String str1 = null;
		  Object token = m_ops.m_tokenQueue.elementAt(m_queueMark++);
		  
		  if (!(token instanceof XNumber)) {
			 if (token instanceof XString) {
				str1 = ((XString)token).toString();  
			 }
			 else {
			    str1 = (String)token;
			 }
		  }
		  else {
			 XNumber xNumber = (XNumber)token;
			 
			 if (xNumber.getXsDecimal() != null) {
				XSDecimal xsDecimal = xNumber.getXsDecimal();
				str1 = xsDecimal.stringValue(); 
			 }
			 else if (xNumber.getXsDouble() != null) {
				XSDouble xsDouble = xNumber.getXsDouble();
				str1 = xsDouble.stringValue();
			 }
			 else if (xNumber.getXsInteger() != null) {
				XSInteger xsInteger = xNumber.getXsInteger();
				str1 = xsInteger.stringValue();
			 }
			 else {
				str1 = xNumber.num() + "";  
			 }
		  }
		  
		  m_token = str1; 
		  
		  m_tokenChar = m_token.charAt(0);
	  }
	  else
	  {
		  m_token = null;
		  m_tokenChar = 0;
	  }
  }

  /**
   * Retrieve a token relative to the current token.
   * 
   * @param posOffset Position relative to current token.
   *
   * @return The string at the given index, or null if the index is out 
   *         of range.
   */
  private final String getTokenRelative(int posOffset)
  {

	  String result = null;

	  int relative = m_queueMark + posOffset;

	  if ((relative > 0) && (relative < m_ops.getTokenQueueSize())) {
		  Object tokenObj1 = m_ops.m_tokenQueue.elementAt(relative);

		  if (tokenObj1 instanceof XString) {
			  result = ((XString)tokenObj1).str();
		  }
		  else if (tokenObj1 instanceof XNumber) {
			  XObject xobj1 = XslTransformEvaluationHelper.getXNumberNormalizedValue((XNumber)tokenObj1);

			  if (xobj1 instanceof XNumber) {
				  result = ((XNumber)xobj1).num() + "";
			  }
			  else {
				  result = XslTransformEvaluationHelper.getStrVal(xobj1);  
			  }
		  }
		  else {
			  result = (String)tokenObj1;
		  }
	  }

	  return result;
  }

  /**
   * Retrieve the previous token from the command and
   * store it in m_token string.
   */
  private final void prevToken()
  {

    if (m_queueMark > 0)
    {
      m_queueMark--;

      m_token = (String) m_ops.m_tokenQueue.elementAt(m_queueMark);
      m_tokenChar = m_token.charAt(0);
    }
    else
    {
      m_token = null;
      m_tokenChar = 0;
    }
  }

  /**
   * Consume an expected token, throwing an exception if it
   * isn't there.
   *
   * @param expected The string to be expected.
   *
   * @throws javax.xml.transform.TransformerException
   */
  private final void consumeExpected(String expected)
          throws javax.xml.transform.TransformerException
  {

	  if (tokenIs(expected))
	  {
		  nextToken();
	  }
	  else
	  {      
		  // Patch for Christina's gripe. She wants her errorHandler to return from
		  // this error and continue trying to parse, rather than throwing an exception.
		  // Without the patch, that put us into an endless loop.
		  // throw new XPathProcessorException(CONTINUE_AFTER_FATAL_ERROR);
		  
		  error(XPATHErrorResources.ER_EXPECTED_BUT_FOUND, new Object[] { expected, m_token });
	  }
  }

  /**
   * Consume an expected token, throwing an exception if it
   * isn't there.
   *
   * @param expected the character to be expected.
   *
   * @throws javax.xml.transform.TransformerException
   */
  private final void consumeExpected(char expected)
          throws javax.xml.transform.TransformerException
  {

	  if (tokenIs(expected))
	  {
		  nextToken();
	  }
	  else
	  {      
		  throw new javax.xml.transform.TransformerException("XPST0003: Expected " + expected + ", but found: " + m_token, m_sourceLocator);

		  // Patch for Christina's gripe. She wants her errorHandler to return from
		  // this error and continue trying to parse, rather than throwing an exception.
		  // Without the patch, that put us into an endless loop.
		  // throw new XPathProcessorException(CONTINUE_AFTER_FATAL_ERROR);
	  }
  }

  /**
   * Warn the user of a problem.
   *
   * @param msg An error msgkey that corresponds to one of the constants found 
   *            in {@link org.apache.xpath.res.XPATHErrorResources}, which is 
   *            a key for a format string.
   * @param args An array of arguments represented in the format string, which 
   *             may be null.
   *
   * @throws TransformerException if the current ErrorListoner determines to 
   *                              throw an exception.
   */
  void warn(String msg, Object[] args) throws TransformerException
  {

	  String fmsg = XSLMessages.createXPATHWarning(msg, args);
	  ErrorListener ehandler = this.getErrorListener();

	  if (ehandler != null)
	  {
		  ehandler.warning(new TransformerException(fmsg, m_sourceLocator));
	  }
  }
  
  private String getXPathStrFromComponentParts(List<String> xpathExprStrPartList) {
      
	  StringBuffer strBuff = new StringBuffer();
      
      Object[] objArr = xpathExprStrPartList.toArray();
      
      for (int idx = 0; idx < objArr.length; idx++) {
          String xpathExprStrPart = null;
          
          boolean isXPathKeyword = false;
          
          if ("$".equals(objArr[idx]) && (idx < (objArr.length - 1))) {
              // There's variable reference within XPath expression string
        	  
              xpathExprStrPart = "$" + objArr[idx + 1];
              idx += 1;
          }
          else {              
              xpathExprStrPart = (String)objArr[idx];
              
              if (XPATH_KEYWORD_LIST.contains(xpathExprStrPart)) {
                 isXPathKeyword = true;   
              }
          }
          
          strBuff.append(isXPathKeyword ? " " + xpathExprStrPart + " " : xpathExprStrPart);
      }
      
      String strResult = strBuff.toString();
      
      return strResult.trim();
  }
  
  /**
   * While traversing XPath expression's token list, we determine within this method,
   * whether the parse of dynamic function call argument details should continue or
   * not. We simultaneously accumulate function call argument details within a list 
   * 'argDetailsStrPartsList' (that has been passed as an argument to this method) 
   * whose contents are accessible to the caller of this method.
   */
  private boolean isXPathDynamicFuncCallParseAhead(List<String> argDetailsStrPartsList, 
		                                           String delim) throws TransformerException {
      boolean isXpathDynamicFuncCallParseAhead = false;
      
      String prevToken = getTokenRelative(-2);
      
      if (tokenIs('(') && (prevToken.equals("(") || prevToken.equals(","))) {
     	 // XPath parse for literal sequence
    	  
     	 StringBuffer strBuff = new StringBuffer();
     	 
     	 strBuff.append(m_token);    	 
     	 consumeExpected('(');
     	 
     	 while (m_token != null) {
     	    if (tokenIs(')')) {
     		   strBuff.append(m_token);
     		   argDetailsStrPartsList.add(strBuff.toString());
     		   consumeExpected(')');
     		   
     		   if (tokenIs(',')) {
     			  argDetailsStrPartsList.add(delim);
     			  nextToken();
     		      m_dynamicFunctionCallArgumentMarker = false;
     		      isXpathDynamicFuncCallParseAhead = true;
     		   }
     		   
     		   break;
     	    }
     	    else {
     		   strBuff.append(m_token);
     		   nextToken();
     	    }
     	 }
      }
      else if (tokenIs('[') && (prevToken.equals("(") || prevToken.equals(","))) {
     	 // XPath parse for literal array
    	  
     	 StringBuffer strBuff = new StringBuffer();
     	 
     	 strBuff.append(m_token);    	 
     	 consumeExpected('[');
     	 
     	 while (m_token != null) {
     	    if (tokenIs(']')) {
     		   strBuff.append(m_token);
     		   argDetailsStrPartsList.add(strBuff.toString());
     		   consumeExpected(']');
     		   
     		   if (tokenIs(',')) {
     			  argDetailsStrPartsList.add(delim);
     			  nextToken();
     		      m_dynamicFunctionCallArgumentMarker = false;
     		      isXpathDynamicFuncCallParseAhead = true;
     		   }
     		   
     		   break;
     	    }
     	    else {
     		   strBuff.append(m_token);
     		   nextToken();
     	    }
     	 }
      }
      else if (lookahead('(', 1)) {
         // The function call argument is itself another function call
         m_dynamicFunctionCallArgumentMarker = true;
         argDetailsStrPartsList.add(m_token);
         nextToken();
         isXpathDynamicFuncCallParseAhead = true;
      }
      else if (tokenIs(')') && lookahead(',', 1)) {
         argDetailsStrPartsList.add(m_token);          
         nextToken();
         argDetailsStrPartsList.add(delim);
         nextToken();
         m_dynamicFunctionCallArgumentMarker = false;
         isXpathDynamicFuncCallParseAhead = true;
      }
      else if (lookahead(',', 1)) {
         argDetailsStrPartsList.add(m_token);
         nextToken();
         
         if (!m_dynamicFunctionCallArgumentMarker) {
            argDetailsStrPartsList.add(delim);
            nextToken();
         }
         else {
            argDetailsStrPartsList.add(m_token);
            nextToken();
         }
         isXpathDynamicFuncCallParseAhead = true; 
      }
      else if (!tokenIs(')')) {
         argDetailsStrPartsList.add(m_token);
         nextToken();
         isXpathDynamicFuncCallParseAhead = true; 
      }
      else {
         String argDetailsAccumulatedStrSoFar = "(" + getStrValueFromStrList(
                                                                  argDetailsStrPartsList) + ")";         
         if (!StringUtil.isStrHasBalancedParentheses(argDetailsAccumulatedStrSoFar, '(', ')')) {
            argDetailsStrPartsList.add(m_token);
            nextToken();
            isXpathDynamicFuncCallParseAhead = true;
         }         
      }

      return isXpathDynamicFuncCallParseAhead; 
  }
  
  /**
   * Given a list of strings, concatenate list items to form
   * a string and return the string formed to the caller of 
   * this method.
   */
  private String getStrValueFromStrList(List<String> strList) {
      String concatenatedStrInfo = "";
      
      for (int idx = 0; idx < strList.size(); idx++) {
         concatenatedStrInfo = concatenatedStrInfo + strList.get(idx);   
      }
      
      return concatenatedStrInfo; 
  }
  
  /**
   * XPath parse for sequence type expressions.
   */
  private void setSequenceTypeOccurenceIndicator(XPathSequenceTypeExpr xpathSequenceTypeExpr, 
                                                                                     boolean isXPathInlineFunctionParse) throws TransformerException {
      if (tokenIs(XPathSequenceTypeSupport.Q_MARK)) {
         xpathSequenceTypeExpr.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.
                                                                                 OccurrenceIndicator.ZERO_OR_ONE);
         nextToken();
      }
      else if (tokenIs(XPathSequenceTypeSupport.STAR)) {
         xpathSequenceTypeExpr.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.
                                                                                 OccurrenceIndicator.ZERO_OR_MANY);
         nextToken();
      }
      else if (tokenIs(XPathSequenceTypeSupport.PLUS)) {
         xpathSequenceTypeExpr.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.
                                                                                 OccurrenceIndicator.ONE_OR_MANY);
         nextToken();
      }
      else if ((m_token != null) && !isXPathInlineFunctionParse && !m_isFunctionArgumentParse) {    	 
         throw new javax.xml.transform.TransformerException("XPST0051 : A sequence type occurence indicator '" + 
                                                                                                           m_token + "', is not recognized.", m_sourceLocator);
      }
  }
  
  /**
   * Given an XML node's raw name like abc:pqr, this method returns
   * a String array having the XML name components 'abc' and 'pqr'
   * within individual array elements.
   */
   private String[] getXmlNamespaceStrComponents(String xmlRawName) {     
      String[] xmlNamespaceStrParts = new String[2];
      
      int idx = xmlRawName.lastIndexOf(':');             
      String localName = null;
      String nsUri = null;
      
      if (idx != -1) {
         nsUri = xmlRawName.substring(0, idx);
         localName = xmlRawName.substring(idx + 1);                
      }
      else {
         localName = xmlRawName;  
      }
      
      xmlNamespaceStrParts[0] = localName;
      xmlNamespaceStrParts[1] = nsUri;
      
      return xmlNamespaceStrParts; 
   }
   
   /**
    * This method supports XPath parse for sequence type expressions.
    */
   private XPathSequenceTypeKindTest constructSequenceTypeKindTestForXDMNodes(XPathSequenceTypeExpr 
                                                                                     xpathSequenceTypeExpr, 
                                                                                     int nodeType, 
                                                                                     boolean isInlineFunction,
                                                                                     boolean isSubExpr) throws TransformerException {

       XPathSequenceTypeKindTest sequenceTypeKindTest = new XPathSequenceTypeKindTest();

       sequenceTypeKindTest.setKindVal(nodeType);          
       nextToken();
       consumeExpected('(');
       String nodeKindTestStr = "";
       
       while (!tokenIs(")") && m_token != null) {
           nodeKindTestStr += m_token;
           nextToken();
       }
       
       if (tokenIs(')')) {
           if (isInlineFunction) {
               nextToken();                
               setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isInlineFunction);  
           }
           else {
               if (lookahead(null, 1)) {
                   nextToken();                
               }
               else if (lookahead(null, 2)) {
                   nextToken();
                   
                   if (!(m_isXPathPredicateParsingActive && tokenIs(']')) && !isSubExpr) {
                      setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isInlineFunction);
                   }                   
               }
               else {
                   throw new javax.xml.transform.TransformerException("XPST0051 : The sequence type expression is "
                                                                                                          + "not well-formed.", m_sourceLocator); 
               }
           }
       }
       else {
           throw new javax.xml.transform.TransformerException("XPST0051 : The sequence type expression is not well-formed. An expected token ')' within "
                                                                                                          + "a sequence type expression is not present.", m_sourceLocator);  
       }

       String[] seqTypeSubParts = nodeKindTestStr.split(",");
       
       if (seqTypeSubParts.length == 1) {
           String[] nsParts = getXmlNamespaceStrComponents(seqTypeSubParts[0]);
           sequenceTypeKindTest.setNodeLocalName(nsParts[0]);
           sequenceTypeKindTest.setNodeNsUri(nsParts[1]);
       }
       else if (seqTypeSubParts.length == 2) {
           String[] nodeNsParts = getXmlNamespaceStrComponents(seqTypeSubParts[0]);
           String[] nodeDataTypeParts = getXmlNamespaceStrComponents(seqTypeSubParts[1]);
           sequenceTypeKindTest.setNodeLocalName(nodeNsParts[0]);
           sequenceTypeKindTest.setNodeNsUri(nodeNsParts[1]);
           sequenceTypeKindTest.setDataTypeLocalName(nodeDataTypeParts[0]);
           sequenceTypeKindTest.setDataTypeNsUri(nodeDataTypeParts[1]);
           
           if (nodeDataTypeParts[1] == null) {
        	  // Check for a possibility, of data type being an user-defined schema type
        	  xpathParseSequenceTypeExprWithUserDefinedType(xpathSequenceTypeExpr, nodeDataTypeParts[0]);
           }
       }
       else if (seqTypeSubParts.length > 2) {
           throw new javax.xml.transform.TransformerException("XPST0051 : The sequence type expression is "
                                                                                                    + "not well-formed.", m_sourceLocator); 
       }

       return sequenceTypeKindTest;
  }

  /**
   * Notify the user of an error, and probably throw an
   * exception.
   *
   * @param msg An error msgkey that corresponds to one of the constants found 
   *            in {@link org.apache.xpath.res.XPATHErrorResources}, which is 
   *            a key for a format string.
   * @param args An array of arguments represented in the format string, which 
   *             may be null.
   *
   * @throws TransformerException if the current ErrorListoner determines to 
   *                              throw an exception.
   */
  void error(String msg, Object[] args) throws TransformerException
  {

	  String fmsg = XSLMessages.createXPATHMessage(msg, args);
	  ErrorListener errHandler = this.getErrorListener();

	  TransformerException te = new TransformerException(fmsg, m_sourceLocator);
	  
	  if (errHandler != null)
	  {
		  errHandler.fatalError(te);
	  }
	  else
	  {
		  throw te;
	  }
  }

  /**
   * This method is added to support DOM 3 XPath API.
   * <p>
   * This method is exactly like error(String, Object[]); except that
   * the underlying TransformerException is 
   * XpathStylesheetDOM3Exception (which extends TransformerException).
   * <p>
   * So older XPath code in Xalan is not affected by this. To older XPath code
   * the behavior of whether error() or errorForDOM3() is called because it is
   * always catching TransformerException objects and is oblivious to
   * the new subclass of XPathStylesheetDOM3Exception. Older XPath code 
   * runs as before.
   * <p>
   * However, newer DOM3 XPath code upon catching a TransformerException can
   * can check if the exception is an instance of XPathStylesheetDOM3Exception
   * and take appropriate action.
   * 
   * @param msg An error msgkey that corresponds to one of the constants found 
   *            in {@link org.apache.xpath.res.XPATHErrorResources}, which is 
   *            a key for a format string.
   * @param args An array of arguments represented in the format string, which 
   *             may be null.
   *
   * @throws TransformerException if the current ErrorListoner determines to 
   *                              throw an exception.
   */
  void errorForDOM3(String msg, Object[] args) throws TransformerException
  {

	String fmsg = XSLMessages.createXPATHMessage(msg, args);
	ErrorListener errHandler = this.getErrorListener();

	TransformerException te = new XPathStylesheetDOM3Exception(fmsg, m_sourceLocator);
	
	if (null != errHandler)
	{
	  errHandler.fatalError(te);
	}
	else
	{
	  throw te;
	}
  }
  /**
   * Dump the remaining token queue.
   * Thanks to Craig for this.
   *
   * @return A dump of the remaining token queue, which may be appended to 
   *         an error message.
   */
  protected String dumpRemainingTokenQueue()
  {

    int q = m_queueMark;
    String returnMsg;

    if (q < m_ops.getTokenQueueSize())
    {
      String msg = "\n Remaining tokens: (";

      while (q < m_ops.getTokenQueueSize())
      {
        String t = (String) m_ops.m_tokenQueue.elementAt(q++);

        msg += (" '" + t + "'");
      }

      returnMsg = msg + ")";
    }
    else
    {
      returnMsg = "";
    }

    return returnMsg;
  }

  /**
   * Given a string, return the corresponding function token.
   *
   * @param key      An XPath function's local name
   * @param nsUri    An XPath function's namespace uri
   *
   * @return   The function ID, which may correspond to one of the FUNC_XXX 
   *           values found in {@link org.apache.xpath.compiler.FunctionTable}, but may 
   *           be a value installed by an external module.
   */
  public static final int getFunctionToken(String key, String nsUri)
  {

	  int tok = -1;

	  Object id;

	  try
	  {
		  // These are nodetests, xpathparser treats them as functions when parsing
		  // a FilterExpr. 
		  id = Keywords.lookupNodeTest(key);

		  if (id == null) {
			  if ((nsUri == null) || ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(nsUri))) {
				  id = m_functionTable.getFunctionIdForXSLBuiltinFunc(key);
			  }
			  else if ((XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(nsUri)) {    	       	   
				  id = m_functionTable.getFunctionIdForXPathBuiltinMathFunc(key);
			  }
			  else if ((XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(nsUri)) {    	       	   
				  id = m_functionTable.getFunctionIdForXPathBuiltinMapFunc(key);
			  }
			  else if ((XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(nsUri)) {     	   
				  id = m_functionTable.getFunctionIdForXPathBuiltinArrayFunc(key);
			  }			  
		  }

		  tok = ((Integer)id).intValue();
	  }
	  catch (NullPointerException npe)
	  {
		  tok = -1;
	  }
	  catch (ClassCastException cce)
	  {
		  tok = -1;
	  }

	  return tok;
  }

  /**
   * Insert room for operation.  This will NOT set
   * the length value of the operation, but will update
   * the length value for the total expression.
   *
   * @param pos The position where the op is to be inserted.
   * @param length The length of the operation space in the op map.
   * @param op The op code to the inserted.
   */
  void insertOp(int pos, int length, int op)
  {

    int totalLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    for (int i = totalLen - 1; i >= pos; i--)
    {
      m_ops.setOp(i + length, m_ops.getOp(i));
    }

    m_ops.setOp(pos,op);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH,totalLen + length);
  }

  /**
   * Insert room for operation.  This WILL set
   * the length value of the operation, and will update
   * the length value for the total expression.
   *
   * @param length The length of the operation.
   * @param op The op code to the inserted.
   */
  void appendOp(int length, int op)
  {

    int totalLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    m_ops.setOp(totalLen, op);
    m_ops.setOp(totalLen + XPathOpMap.MAPINDEX_LENGTH, length);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, totalLen + length);
  }

  // ============= EXPRESSIONS FUNCTIONS =================
  
  /**
   * 
   * Expr   ::=   ExprSingle ("," ExprSingle)*
   * 
   * @throws javax.xml.transform.TransformerException
   */
  protected void Expr() throws javax.xml.transform.TransformerException
  {	  	 	  
	  
	  if ((m_isXPathExprBeginParse || m_isSequenceOperand) && isLiteralSequenceOrArrayBegin()) {
    	  /**
		   * We consider XPath parse for sequence and array, in similar way. 
		   * These are syntactically different only by virtue of sequence/array 
    	   * expression's left most and right most delimiter characters.
		   */		  		  
    	  
    	  boolean isSequenceConstructor = false;    	  
    	  
    	  if (tokenIs("(")) {    		  
    		  isSequenceConstructor = true; 
    	  }
    	  
    	  boolean isSquareArrayConstructor = false;    	  
    	  
    	  if (tokenIs("[")) {
    		 isSquareArrayConstructor = true; 
    	  }
    	  
    	  boolean isCurlyArrayConstructor = false;
    	  
    	  if (tokenIs(Keywords.ARRAY)) {
    		 isCurlyArrayConstructor = true; 
    	  }
    	  
          nextToken();
          
          if (isCurlyArrayConstructor) {
        	 consumeExpected('{'); 
          }
          
          TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
          
          if (isSequenceConstructor && tokenIs(')')) {
        	  if (lookahead(null, 1)) {        		          		  
        		  xpathParseEmptyLiteralSequence();
        		  
        		  return;
        	  }        		  
        	  else if ((lookahead(Keywords.PLUS, 1) || lookahead(Keywords.MINUS, 1) || lookahead(Keywords.MULT, 1) || lookahead(Keywords.DIV, 1) || lookahead(Keywords.MOD, 1) 
										        				                                           || lookahead(Keywords.IDIV, 1) || lookahead(Keywords.TO, 1) || lookahead(Keywords.VC_EQ, 1) 
										        				                                           || lookahead(Keywords.VC_NE, 1) || lookahead(Keywords.VC_GT, 1) || lookahead(Keywords.VC_LT, 1)
										        				                                           || lookahead(Keywords.VC_LE, 1) || lookahead(Keywords.VC_GE, 1) || lookahead(Keywords.STR_CONCAT, 1))) {	      	        		          		  
        		  TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
        		  
        		  consumeExpected(')');
        		  
        		  String xpathOpStr = m_token;
        		  
        		  nextToken();

        		  StringBuffer strBuff = new StringBuffer();
        		  String str2 = null;

        		  boolean isXPathExprOk = false;        		 

        		  if (tokenIs('(')) {
        			  // An XPath 3.1 operator's second operand is a literal
        			  // sequence constructor.

        			  while (m_token != null) {
        				  strBuff.append(m_token + " ");
        				  str2 = (strBuff.toString()).trim();

        				  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
        					  consumeExpected(')'); 

        					  isXPathExprOk = true;

        					  break;
        				  }

        				  nextToken();
        			  }
        			  
        			  if (isXPathExprOk && (Keywords.STR_CONCAT).equals(xpathOpStr)) {
        				  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        				  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_STR_CONCAT);

        				  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        				  XPath3IdentityExpr xpathIdentityExpr1 = new XPath3IdentityExpr();        					         					         					 
        				  xpathIdentityExpr1.setXpathExprStr("()");

        				  m_xpathIdentityExprList.add(xpathIdentityExpr1);

        				  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        				  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

        				  XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
        				  xpathIdentityExpr2.setXpathExprStr(str2);

        				  m_xpathIdentityExprList.add(xpathIdentityExpr2);

        				  if (m_token != null) {
        				     ExprSingle();
        				  }
        			  }
        			  else if (isXPathExprOk) {
        				  /**
        				   * For an XPath operator omit the second argument,
        				   * and return an XPath 3.1 empty sequence as result.
        				   */
        				  
        				  restoreTokenQueueXPathParsePos(prevTokenQueuePos2);
        				  
        				  xpathParseEmptyLiteralSequence();
        				  
        				  // Skip further tokens
        				  
        				  while (m_token != null) {
        					 nextToken(); 
        				  }
        				  
        				  return;
        			  }
        			  else {
        				  error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ xpathOpStr + " ..." }); 
        			  }
        		  }
        		  else if (lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))) {
        			  // An XPath 3.1 operator's second operand is a function call

        			  if (lookahead('(', 1)) {
        				  nextToken();    				     				 
        			  }
        			  else if (lookahead(':', 1) && lookahead('(', 3)) {
        				  nextToken();    				      				  
        				  consumeExpected(':');
        				  nextToken();
        			  }

        			  while (m_token != null) {
        				  strBuff.append(m_token + " ");
        				  str2 = (strBuff.toString()).trim();

        				  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
        					  consumeExpected(')'); 

        					  isXPathExprOk = true;

        					  break;
        				  }

        				  nextToken();
        			  }    				      				  

        			  if (!isXPathExprOk) {
        				  error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ xpathOpStr + " ..." }); 
        			  }
        		  }
        		  else {
        			  restoreTokenQueueXPathParsePos(prevTokenQueuePos2);
        		  
        			  xpathParseEmptyLiteralSequence();
        			  
        			  // Skip further tokens
        			  
        			  while (m_token != null) {
        				 nextToken(); 
        			  }
        		  }

        		  return;
        	  }	        		  
        	  else if (lookahead('|', 1) || lookahead(Keywords.UNION, 1)) {
        		  // An XPath expression is like, () | ...
        		  
        		  consumeExpected(')');        		  
        		  
        		  nextToken();
        		  
        		  Expr();
        	  }
        	  else if (lookahead(Keywords.INTERSECT, 1) || lookahead(Keywords.EXCEPT, 1) || lookahead(Keywords.TO, 1)) {
        		  // An XPath expression is like, () intersect ...
        		  //, () except ..., () to ...
        		  
        		  consumeExpected(')');        		  
        		  
        		  nextToken(); 
        		  
        		  // Result for this, XPath 3.1 'intersect', 'except', 'to' operator
        		  // is an xdm empty sequence.
        		  
        		  if (m_token != null) {
        			  /**
        			   * We assume here, that anything after XPath token 'intersect', 'except',
        			   * 'to' is XPath 'intersect', 'except', 'to' operator's second operand 
        			   * which is upto XPath expression's last token and we don't do syntax 
        			   * check on XPath 'intersect', 'except', 'to' operator's second operand. 
        			   */
        			  
        			  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        			  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			  List<String> seqOrArrayXPathItems = new ArrayList<String>();

        			  seqOrArrayXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

        			  m_xpathSequenceConstructor = new XPathSequenceConstructor();              
        			  m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);
        			  
        			  return;
        		  }        		          		  
        	  }
        	  else {
        		  // An XPath expression is of the form, () = ... , () >= ...         		  
        		  xpathParseEmptySequenceGeneralCmp();
        		  
        		  return;
        	  }
          }          
          else if (((isSquareArrayConstructor && tokenIs(']')) || (isCurlyArrayConstructor && tokenIs('}'))) && lookahead(null, 1)) {
             // An XPath expression is [], or {}
        	  
             xpathParseEmptyLiteralArray();
             
             return;             
          }
          else if (isSequenceConstructor) {
        	 StringBuffer strBuff = new StringBuffer();        	 
        	 String str1 = null;        	 
        	 
        	 strBuff.append("(");
        	 
        	 boolean isXpathExprOk = false;
        	 
        	 while (m_token != null) {
        		strBuff.append(m_token + " ");
        		str1 = (strBuff.toString()).trim();
        		
        		if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
        			consumeExpected(')');
        			
        			if (tokenIs(',')) {
        			   continue;	
        			}
        			
        			isXpathExprOk = true;
        			
        			break;
        		}
        		
        		nextToken();
        	 }
        	 
        	 if (isXpathExprOk && tokenIs(Keywords.XPATH_SIMPLE_MAP_OP) && !lookahead('=', 1)) {
        		 // An XPath 3.1 parse for simple map operator, '!'
        		
        		 consumeExpected(Keywords.XPATH_SIMPLE_MAP_OP);

        		 strBuff = new StringBuffer();
        		 String str2 = null;
        		 
        		 boolean isXpathArrowOp = false;

        		 while (m_token != null) {
        			 strBuff.append(m_token + " ");
        			 str2 = (strBuff.toString()).trim();
        			 
        			 if (tokenIs(Keywords.XPATH_ARROW_OP) && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')
        					                              && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')
        					                              && StringUtil.isStrHasBalancedParentheses(str2, '{', '}')) {
        				isXpathArrowOp = true;
        				
        				int idx = str2.indexOf(Keywords.XPATH_ARROW_OP);
        				str2 = (str2.substring(0, idx)).trim();
        				
        				break;
        			 }
        			 
        			 nextToken();
        		 }
        		 
        		 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        		 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
        		 
        		 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        		 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        		 List<String> seqConstructorXPathParts = new ArrayList<String>();
        		 seqConstructorXPathParts.add(str1);

        		 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        		 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        		 m_xpathSequenceConstructor = xPathSeqConstructor; 
        		 
        		 m_xpathSequenceConstructor.setXPathOp(Keywords.XPATH_SIMPLE_MAP_OP);
        		 
        		 if (str2.length() > 0) {
        			m_xpathSequenceConstructor.setXPathSuffixStr(str2); 
        		 }
        		 
        		 if (isXpathArrowOp) {
        			 consumeExpected(Keywords.XPATH_ARROW_OP);

        			 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);

        			 FunctionCall();
        		 }

        		 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        				                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 
        		 
        		 return;
        	 }
        	 else if (isXpathExprOk && tokenIs('[')) {
        		 // XPath parse for predicate, preceded by an XPath 
        		 // sequence constructor.
        		 
        		 strBuff = new StringBuffer();
        		 String str2 = null;
        		 String str3 = null;
        		 
        		 boolean isXPathExprOk2 = false;
        		 
        		 while (m_token != null) {
        		    strBuff.append(m_token + " ");
        		    str2 = (strBuff.toString()).trim();
        		    
        		    if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
        		       isXPathExprOk2 = true;
        		       
        		       consumeExpected(']');
        		               		       
        		       str2 = (str2.substring(1, str2.length() - 1)).trim();
        		       
        		       if (lookahead(null, 1)) {        		       
        		          break;
        		       }
        		       else if (tokenIs('(')) {
        		    	  isXPathExprOk2 = false;
        		    	  
        		    	  strBuff = new StringBuffer();
        		    	  
        		    	  while (m_token != null) {
        		    		 strBuff.append(m_token + " ");
        		    		 str3 = (strBuff.toString()).trim();
        		    		 
        		    		 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str3, '(', ')') 
        		    				                                                                   && lookahead(null, 1)) {
        		    			isXPathExprOk2 = true;
        		    			
        		    			consumeExpected(')');
        		    			
        		    			break;
        		    		 }
        		    		 
        		    		 nextToken();
        		    	  }
        		       }
        		       else {
        		    	  isXPathExprOk2 = false;
        		    	  
        		    	  break;
        		       }
        		    }
        		    
        		    nextToken();
        		 }        		 
        		         		 
        		 if (isXPathExprOk2 && (str2.indexOf('[') == str2.lastIndexOf('[')) 
        				                                                          && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
        			// This may handle only one XPath predicate
        			 
        			str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);        			 
        			str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
        			
        			if (str3 != null) {
        			   str3 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str3);
        			}
        			
        			int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        			appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			List<String> seqConstructorXPathParts = new ArrayList<String>();
        			seqConstructorXPathParts.add(str1);

        			XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        			xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        			m_xpathSequenceConstructor = xPathSeqConstructor;
        			m_xpathSequenceConstructor.setXPathPredicateExpr(str2);
        			m_xpathSequenceConstructor.setXPathSuffixStr(str3);

        			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

        			return;
        		 }
        		 else {
        			restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
        		 }
        	 }
        	 else if (isXpathExprOk && (tokenIs(Keywords.PLUS) || tokenIs(Keywords.MINUS) || tokenIs(Keywords.MULT) 
        			                                                               || tokenIs(Keywords.DIV) || tokenIs(Keywords.MOD) || tokenIs(Keywords.IDIV))
        			                                                                 && !m_isSequenceTypeXPathExpr) {        		 
                 /**
                  * An XPath 3.1 literal sequence constructor is, followed by an 
                  * XPath operator +, -, '*', "div", "mod", "idiv" and subsequently 
                  * followed by an XPath respective operator's second operand.         		 
                  */ 
        		 
        		 String xpathOpStr = m_token;
        		         		         		 
        		 nextToken();
        		 
        		 if (!(lookahead(Keywords.VC_EQ, 1) || lookahead(Keywords.VC_NE, 1) || lookahead(Keywords.VC_LT, 1) 
        				                                        || lookahead(Keywords.VC_GT, 1) || lookahead(Keywords.VC_LE, 1) 
        				                                        || lookahead(Keywords.VC_GE, 1))) {
        			 /**
        			  * XPath 3.1 operators "eq", "ne", "lt", "gt", "le", "ge" 
        			  * have higher precedence than, XPath operators "+", "-", "*", 
        			  * "div", "mod", "idiv".
        			  */
        			 
        			 if (!tokenIs('(')) {        			         			 
        				 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        				 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        				 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        				 List<String> seqConstructorXPathParts = new ArrayList<String>();
        				 seqConstructorXPathParts.add(str1);

        				 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        				 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        				 m_xpathSequenceConstructor = xPathSeqConstructor;        		         		 

        				 if ((Keywords.PLUS).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_PLUS);
        				 }
        				 else if ((Keywords.MINUS).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_MINUS);
        				 }
        				 else if ((Keywords.NODETYPE_ANYELEMENT_STRING).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_MULT);
        				 }
        				 else if ((Keywords.DIV).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_DIV);
        				 }
        				 else if ((Keywords.IDIV).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IDIV);
        				 }
        				 else if ((Keywords.MOD).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_MOD);
        				 }        				  

        				 ExprSingle();

        				 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        						                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

        				 return;
        			 }        		 
        			 else {
        				 boolean isXpathExprOk2 = false;

        				 StringBuffer strBuff2 = new StringBuffer();
        				 String str2 = null;

        				 while (m_token != null) {
        					 strBuff2.append(m_token + " ");
        					 str2 = (strBuff2.toString()).trim();

        					 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
        						 consumeExpected(')');

        						 isXpathExprOk2 = true;

        						 break;
        					 }

        					 nextToken();
        				 }

        				 if (isXpathExprOk2) {
        					 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        					 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        					 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        					 List<String> seqConstructorXPathParts = new ArrayList<String>();
        					 seqConstructorXPathParts.add(str1);

        					 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        					 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        					 m_xpathSequenceConstructor = xPathSeqConstructor;        		         		 

        					 if ((Keywords.PLUS).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.OP_PLUS);
        					 }
        					 else if ((Keywords.MINUS).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.OP_MINUS);
        					 }
        					 else if ((Keywords.NODETYPE_ANYELEMENT_STRING).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.OP_MULT);
        					 }
        					 else if ((Keywords.DIV).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.OP_DIV);
        					 }
        					 else if ((Keywords.IDIV).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IDIV);
        					 }
        					 else if ((Keywords.MOD).equals(xpathOpStr)) {
        						 insertOp(opPos, 2, OpCodes.OP_MOD);
        					 }        					 

        					 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);
        					 
        					 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

        					 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        					 xpathIdentityExpr.setXpathExprStr(str2);
        					 
        					 m_xpathIdentityExprList.add(xpathIdentityExpr);

        					 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        							                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

        					 return;
        				 }
        				 else {
        					 restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
        				 }
        			 }
        		 }
        		 else {
        			restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        		 }
             }
        	 else if (isXpathExprOk && (tokenIs(Keywords.VC_EQ) || tokenIs(Keywords.VC_NE) || tokenIs(Keywords.VC_LT) || tokenIs(Keywords.VC_GT) 
        			                                                   || tokenIs(Keywords.VC_LE) || tokenIs(Keywords.VC_GE) || tokenIs(Keywords.XPATH_ARROW_OP)
                                                                       || tokenIs('=') || tokenIs('!') || tokenIs('<') 
                                                                       || tokenIs('>')) && !m_isSequenceTypeXPathExpr) {
        		 /**
                  * An XPath 3.1 literal sequence constructor is, followed by one 
                  * of the XPath 3.1 value or general comparison operators, and 
                  * subsequently followed by an XPath respective operator's 
                  * second operand.         		 
                  */ 
        		 
        		 String xpathOpStr = m_token;
        		         		         		 
        		 nextToken();
        		 
        		 if ("!".equals(xpathOpStr) && tokenIs('=')) {
        			xpathOpStr += "=";
        			nextToken();
        		 }
        		 else if ("<".equals(xpathOpStr) && tokenIs('=')) {
         			xpathOpStr += "=";
         			nextToken();
         		 }
        		 else if (">".equals(xpathOpStr) && tokenIs('=')) {
          			xpathOpStr += "=";
          			nextToken();
          		 }
        		 else if (">".equals(xpathOpStr) && tokenIs('>')) {
        			 xpathOpStr += ">";
        			 nextToken();
        		 }
        		 else if ("<".equals(xpathOpStr) && tokenIs('<')) {
        			 xpathOpStr += "<";
        			 nextToken();
        		 }
        		 
        		 TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
        		 
        		 if ((Keywords.XPATH_ARROW_OP).equals(xpathOpStr)) {        			         			 
        			 strBuff = new StringBuffer();
        			 String str2 = null;

        			 String funcCallStr = "";

        			 boolean isXPathExprOk = false;

        			 if (tokenIs('(')) {
        				 if (lookahead(':', 2)) {
        					 consumeExpected('(');        					 
        					 funcCallStr += m_token;        					 
        					 nextToken();        					 
        					 funcCallStr += m_token;        					 
        					 consumeExpected(':');

        					 if (m_token.contains("#")) {
        						 int idx = m_token.indexOf('#');
        						 funcCallStr += m_token.substring(0, idx);
        						 
        						 nextToken();        						 
        						 consumeExpected(')');
        						 
        						 isXPathExprOk = true;
        					 }        					 
        				 }
        				 else if (lookahead(')', 2)) {
        					 consumeExpected('(');

        					 if (m_token.contains("#")) {
        						 int idx = m_token.indexOf('#');
        						 funcCallStr += m_token.substring(0, idx);
        						 
        						 nextToken();        						 
        						 consumeExpected(')');
        						 
        						 isXPathExprOk = true;
        					 }        					 
        				 }

        				 if (isXPathExprOk) {
        					 isXPathExprOk = false;        					         					 

        					 StringBuffer strBuff2 = new StringBuffer();
        					 String str3 = null;            				              				  

        					 while (m_token != null) {
        						 strBuff2.append(m_token + " ");
        						 str3 = (strBuff2.toString()).trim();

        						 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str3, '(', ')')) {
        							 consumeExpected(')');        							 

        							 funcCallStr += str3;            						 
        							 str2 = funcCallStr;

        							 isXPathExprOk = true;

        							 break;
        						 }

        						 nextToken();
        					 }
        				 }

        				 if (isXPathExprOk) {
        					 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        					 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        					 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        					 List<String> seqConstructorXPathParts = new ArrayList<String>();
        					 seqConstructorXPathParts.add(str1);

        					 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        					 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        					 m_xpathSequenceConstructor = xPathSeqConstructor;

        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);

        					 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        					 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

        					 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        					 xpathIdentityExpr.setXpathExprStr(str2);

        					 m_xpathIdentityExprList.add(xpathIdentityExpr);

        					 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        							                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

        					 return;
        				 }
        				 else {
        					 restoreTokenQueueXPathParsePos(prevTokenQueuePos2);
        				 }
        			 }        			 
        		 }        				           			        			 
        		 
        		 if (tokenIs('[')) {
        			int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
        			
        			appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        			List<String> seqConstructorXPathParts = new ArrayList<String>();
        			seqConstructorXPathParts.add(str1);

        			XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        			xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        			m_xpathSequenceConstructor = xPathSeqConstructor;
        			
        			if ("=".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_EQUALS);
        			}
        			else if ("!=".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_NOTEQUALS);
        			}
        			else if ("<".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_LT);
        			}
        			else if ("<=".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_LTE);
        			}
        			else if (">".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_GT);
        			}
        			else if (">=".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.OP_GTE);
        			}
        			else if (">>".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_FOLLOWS);
        			}
        			else if ("<<".equals(xpathOpStr)) {
        				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_PRECEDE);
        			}
        			 
        			StringBuffer strBuff2 = new StringBuffer();
        			String str2 = null;
        			
        			boolean isXpathExprOk2 = false;
        			
        			while (m_token != null) {
        			   strBuff2.append(m_token + " ");
        			   str2 = (strBuff2.toString()).trim();
        			   
        			   if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
                          consumeExpected(']');        				   
        				   
        				  isXpathExprOk2 = true;
        				  
        				  break;
        			   }
        			   
        			   nextToken();
        			}
        			
        			if (isXpathExprOk2) {        				        				
        				appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        				str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

        				XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        				xpathIdentityExpr.setXpathExprStr(str2);

        				m_xpathIdentityExprList.add(xpathIdentityExpr);
        				
        				m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

                        return;
        			}
        			else {
        			   restoreTokenQueueXPathParsePos(prevTokenQueuePos);	
        			}
        		 }        		 
        		 else if (!tokenIs('(')) {        			         			 
    				 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    				 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    				 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

    				 List<String> seqConstructorXPathParts = new ArrayList<String>();
    				 seqConstructorXPathParts.add(str1);

    				 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    				 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

    				 m_xpathSequenceConstructor = xPathSeqConstructor;        		         		 

    				 if ((Keywords.VC_EQ).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_EQUALS);
    				 }
    				 else if ((Keywords.VC_NE).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_NOT_EQUALS);
    				 }
    				 else if ((Keywords.VC_LT).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LT);
    				 }
    				 else if ((Keywords.VC_GT).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GT);
    				 }
    				 else if ((Keywords.VC_LE).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LE);
    				 }
    				 else if ((Keywords.VC_GE).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GE);
    				 }
    				 else if ("=".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_EQUALS);
    				 }
    				 else if ("!=".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_NOTEQUALS);
    				 }
    				 else if ("<".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_LT);
    				 }
    				 else if ("<=".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_LTE);
    				 }
    				 else if (">".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_GT);
    				 }
    				 else if (">=".equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.OP_GTE);
    				 }
    				 else if ((Keywords.XPATH_ARROW_OP).equals(xpathOpStr)) {
    					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);
    				 }
    				 else if (">>".equals(xpathOpStr)) {
         				 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_FOLLOWS);
         			 }
         			 else if ("<<".equals(xpathOpStr)) {
         				 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_PRECEDE);
         			 }

    				 strBuff = new StringBuffer();
    				 String str2 = null;
    				 
    				 while (m_token != null) {
    					strBuff.append(m_token + " ");    					
    					
    					nextToken();
    				 }
    				 
    				 str2 = (strBuff.toString()).trim();
    				 
    				 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);
					 
					 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);     					 

					 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
					 xpathIdentityExpr.setXpathExprStr(str2);
					 
					 m_xpathIdentityExprList.add(xpathIdentityExpr);

					 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
							                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

					 return;
    			 }        		 
    			 else {
    				 boolean isXpathExprOk2 = false;

    				 StringBuffer strBuff2 = new StringBuffer();
    				 String str2 = null;

    				 while (m_token != null) {
    					 strBuff2.append(m_token + " ");
    					 str2 = (strBuff2.toString()).trim();

    					 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    						 consumeExpected(')');

    						 isXpathExprOk2 = true;

    						 break;
    					 }

    					 nextToken();
    				 }

    				 if (isXpathExprOk2) {
    					 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);    					 

    					 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    					 
    					 String str1_a = str1.replaceAll("\\s*", "");
    					 
    					 if (str1_a.startsWith("(") && str1_a.endsWith("))")) {
    						 str1 = (str1.substring(1, str1.length() - 1)).trim();

    						 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);   					 

    						 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    						 xpathIdentityExpr.setXpathExprStr(str1);

    						 m_xpathIdentityExprList.add(xpathIdentityExpr);
    					 }
    					 else {
    						appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
    						
    						List<String> seqConstructorXPathParts = new ArrayList<String>();
    						seqConstructorXPathParts.add(str1);

    						XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    						xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

    						m_xpathSequenceConstructor = xPathSeqConstructor; 
    					 }    					        		         		 

    					 if ((Keywords.VC_EQ).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_EQUALS);
        				 }
        				 else if ((Keywords.VC_NE).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_NOT_EQUALS);
        				 }
        				 else if ((Keywords.VC_LT).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LT);
        				 }
        				 else if ((Keywords.VC_GT).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GT);
        				 }
        				 else if ((Keywords.VC_LE).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LE);
        				 }
        				 else if ((Keywords.VC_GE).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GE);
        				 }
        				 else if ("=".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_EQUALS);
        				 }
        				 else if ("!=".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_NOTEQUALS);
        				 }
        				 else if ("<".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_LT);
        				 }
        				 else if ("<=".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_LTE);
        				 }
        				 else if (">".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_GT);
        				 }
        				 else if (">=".equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.OP_GTE);
        				 }
        				 else if ((Keywords.XPATH_ARROW_OP).equals(xpathOpStr)) {
        					 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);
        				 }
        				 else if (">>".equals(xpathOpStr)) {
             				 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_FOLLOWS);
             			 }
             			 else if ("<<".equals(xpathOpStr)) {
             				 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_PRECEDE);
             			 }

    					 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);
    					 
    					 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);     					 

    					 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    					 xpathIdentityExpr.setXpathExprStr(str2);
    					 
    					 m_xpathIdentityExprList.add(xpathIdentityExpr);

    					 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    							                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

    					 return;
    				 }
    				 else {
    					 restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
    				 }
    			 }
        	 }
        	 else if (isXpathExprOk && tokenIs(Keywords.INSTANCE) && lookahead(Keywords.OF, 1)) {
        		 consumeExpected(Keywords.INSTANCE);
        		 consumeExpected(Keywords.OF);
        		 
        		 str1 = (str1.substring(1, str1.length() - 1)).trim();
        		 
        		 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
        		 
        		 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        		 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_INSTANCE_OF);
        		 
        		 List<String> seqConstructorXPathParts = new ArrayList<String>();
				 seqConstructorXPathParts.add(str1);

				 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
				 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

				 m_xpathSequenceConstructor = xPathSeqConstructor;
        		 
        		 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
        		 
        		 m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false);
        		 
        		 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                             m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

                 return;
        	 }
        	 else if (isXpathExprOk && (tokenIs(Keywords.INTERSECT) || tokenIs(Keywords.EXCEPT))) {
        		 
        		 String xpathOpStr = null;
        		 
        		 if (tokenIs(Keywords.INTERSECT)) {
        			xpathOpStr = Keywords.INTERSECT;  
        		 }
        		 else if (tokenIs(Keywords.EXCEPT)) {
        			xpathOpStr = Keywords.EXCEPT; 
        		 }
        		 
        		 nextToken();
        		 
        		 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
        		 
        		 if ((Keywords.INTERSECT).equals(xpathOpStr)) {
        		    m_xpath_intersect_lstr = str1;
        		 }
        		 else if ((Keywords.EXCEPT).equals(xpathOpStr)) {
        			m_xpath_except_lstr = str1;
         		 }
        		 
        		 strBuff = new StringBuffer();
        		 String str2 = null;
        		 
        		 while (m_token != null) {
        			strBuff.append(m_token + " ");
        			str2 = (strBuff.toString()).trim();
        			
        			nextToken();
        		 }
        		 
        		 if (StringUtil.isStrHasBalancedParentheses(str2, '(', ')') && 
        			                                                       StringUtil.isStrHasBalancedParentheses(str2, '[', ']') && 
        			                                                       StringUtil.isStrHasBalancedParentheses(str2, '{', '}')) {
        			 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
            		         			 
        			 if ((Keywords.INTERSECT).equals(xpathOpStr)) {
             		    m_xpath_intersect_rstr = str2;
             		 }
             		 else if ((Keywords.EXCEPT).equals(xpathOpStr)) {
             			m_xpath_except_rstr = str2;
              		 }
            		 
        			 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
            		 
        			 if ((Keywords.INTERSECT).equals(xpathOpStr)) {
            		    insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_INTERSECT);
        			 }
        			 else if ((Keywords.EXCEPT).equals(xpathOpStr)) {
             		    insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_EXCEPT);
         			 }
            		 
            		 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                                 m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

                     return; 
        		 }
        		 else {
        			 restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        		 }
        	 }
        	 else if (isXpathExprOk && (m_token == null)) {
        		 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
        		 
        		 int size1 = str1.length();
        		 
        		 String str1_a = "";
        		 
        		 List<String> strList = new ArrayList<String>();
        		 
        		 for (int idx = 0; idx < size1; idx++) {
        			 char c1 = str1.charAt(idx);

        			 if (c1 != ',') {
        				 str1_a += c1;        				
        			 }
        			 else if (StringUtil.isStrHasBalancedParentheses(str1_a, '(', ')')) {
        				 strList.add(str1_a.trim());
        				 str1_a = "";

        				 continue;
        			 }
        			 else {
        				 str1_a += c1;
        			 }
        		 }
        		 
        		 if (!"".equals(str1_a.trim())) {
        			strList.add(str1_a.trim()); 
        		 }
        		 
        		 int size2 = strList.size();
        		        
        		 if (size2 == 1) {
        			 String str1_b = strList.get(0);        			 
        			 
        			 boolean isXPathExprKind2 = xpathSimpleOrExpr();
        			 
        			 if (isXPathExprKind2) {        				 
        				 ObjectVector tokenQueue = m_ops.getTokenQueue(); 
        				 
        				 // Reset the XPath parse position to the first token        				 
        				 m_queueMark = 1;
        				 m_token = getStrValueFromTokenObj(tokenQueue.elementAt(m_queueMark - 1));
        				 m_tokenChar = m_token.charAt(0);
        				 
        				 OrExpr();
        				 
        				 return;
        			 }        			 
        			 else if (str1_b.startsWith("(") && str1_b.endsWith(")") && !str1_b.contains(",")) {        				 
        				 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
        				 
        				 str1_b = (str1_b.substring(1, str1_b.length() - 1)).trim();

        				 str1_b = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1_b);        				 

        				 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        				 xpathIdentityExpr.setXpathExprStr(str1_b);
        				 
        				 if (str1_b.startsWith(Keywords.FUNCTION)) {
        					xpathIdentityExpr.setIsSequenceType(true); 
        				 }

        				 m_xpathIdentityExprList.add(xpathIdentityExpr);
        				 
        				 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

            			 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
            					                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

            			 return;
        			 }
        			 else {
        			     restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        			 }
        		 }      		 
        		 else if (size2 > 1) {
        			 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        			 List<String> seqConstructorXPathParts = new ArrayList<String>();
        			 
        			 for (int idx = 0; idx < size2; idx++) {
        			    seqConstructorXPathParts.add(strList.get(idx));
        			 }

        			 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        			 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

        			 m_xpathSequenceConstructor = xPathSeqConstructor;

        			 appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        					                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);        		 

        			 return;
        		 }
        		 else {
        			 restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        		 }
        	 }
        	 else {
        		 restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
        	 }
          }
          
          if (m_token == null) {
        	 return; 
          }
          
          if (isSequenceConstructor && tokenIs(Keywords.IF) || tokenIs(Keywords.SOME) || tokenIs(Keywords.EVERY) || 
        		                                                                                                 tokenIs(Keywords.LET) || tokenIs(Keywords.FOR)) {
        	  // An XPath expression is of the form, '(' 'if' ... ')' , '(' 'some' ... ')' 
        	  
        	  String lStr = null;
        	  String rStr = null;
        	  String xpathOpStr = null;

        	  boolean isXPathExprOk = false;

        	  StringBuffer strBuff = new StringBuffer();
        	  
        	  while (m_token != null) {
        		  if (tokenIs(')')) {
        			  lStr = (strBuff.toString()).trim();
        			  
        			  if (StringUtil.isStrHasBalancedParentheses(lStr, '(', ')')) {        			  
        				  consumeExpected(')');        			  
        				  
        				  if (tokenIs(Keywords.PLUS) || tokenIs(Keywords.MINUS) || tokenIs(Keywords.MULT) || tokenIs(Keywords.IDIV) || tokenIs(Keywords.DIV) || tokenIs(Keywords.MOD) || 
        						                                                                                  tokenIs(Keywords.VC_EQ) || tokenIs(Keywords.VC_NE) || tokenIs(Keywords.VC_LT) || tokenIs(Keywords.VC_GT) || 
        						                                                                                  tokenIs(Keywords.VC_LE) || tokenIs(Keywords.VC_GE)) {
        					  xpathOpStr = m_token;
        					  nextToken();
        					  
        					  StringBuffer strBuff2 = new StringBuffer();
        					  
        					  while (m_token != null) {        					 
        						  strBuff2.append(m_token + " ");
        						  nextToken();
        					  }

        					  rStr = (strBuff2.toString()).trim();

        					  isXPathExprOk = true;
        					  
        					  break;
        				  }
        			  }
        		  }

        		  strBuff.append(m_token + " ");

        		  nextToken();
        	  }

        	  if (isXPathExprOk) {
        		  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
        		  
        		  m_sequenceBinaryOpExpr = new XPathSequenceBinaryOpExpr();
        		  
        		  lStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(lStr);
        		  
        		  m_sequenceBinaryOpExpr.setLeftStr(lStr);
        		  m_sequenceBinaryOpExpr.setRightStr(rStr);
        		  m_sequenceBinaryOpExpr.setXPathOpStr(xpathOpStr);
        		  
        		  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQ_BINARY_EXPR);
        		  
        		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                          								      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

        		  return; 
        	  }
        	  else {
        		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        	  }
          }          
          else {
        	  StringBuffer strBuff1 = new StringBuffer();
        	  StringBuffer strBuff2 = new StringBuffer();
        	  
        	  String xpathOpName = null;        	  
        	          	  
        	  String xpathPredicateExpr = null;
        	  strBuff1.append('(' + " ");
        	  
        	  boolean isExpectedXPathStr = false;
        	  
        	  while (m_token != null) {
        		 if (!tokenIs('[')) {
        			strBuff1.append(m_token + " "); 
        		 }
        		 else {        			 
        			 consumeExpected('[');
        			 xpathPredicateExpr = "[";
        			 
        			 if (m_tokenChar == '$') {
        				 consumeExpected('$');
        				 xpathPredicateExpr += m_tokenChar;        				 
        				 nextToken();
        				 xpathPredicateExpr += m_token;
        				 xpathPredicateExpr += "]";
        			 }
        			 else {
        				 xpathPredicateExpr += m_token;
        				 nextToken();
        				 xpathPredicateExpr += "]";        				 
        			 }
        			 
        			 if (tokenIs(']')) {
        				consumeExpected(']');
        				
        				isExpectedXPathStr = true;
        			 }        			         			         			 
        			 
        			 break;
        		 }
        		 
        		 nextToken();
        	  }
        	  
        	  String xpathLStr = (strBuff1.toString()).trim();
        	  String xpathRStr = null;        	          	  
        	  
        	  if (isExpectedXPathStr && xpathLStr.startsWith("(") && xpathLStr.endsWith(")")) {
        		  if (StringUtil.isStrHasBalancedParentheses(xpathLStr, '(', ')')) {
        			  String logicalOpStr = null;
        			  
        			  if (tokenIs(Keywords.CAST) || tokenIs(Keywords.CASTABLE) || tokenIs(Keywords.TREAT)) {
        				  xpathOpName = m_token;
        				  nextToken();
        				  consumeExpected(Keywords.AS);        			
        				  
        				  while (m_token != null) {
        					  if (tokenIs(Keywords.OR) || tokenIs(Keywords.AND)) {
        						  logicalOpStr = m_token;
        						  
        						  break;
        					  }
        					  else {
        						  strBuff2.append(m_token);
        						  nextToken();
        					  }
        				  }        				  
        				  
        				  xpathRStr = strBuff2.toString();
        			  }
        			  else if (tokenIs(Keywords.INSTANCE)) {
        				  xpathOpName = m_token;
        				  nextToken();
        				  consumeExpected(Keywords.OF);         			
        				  
        				  while (m_token != null) {
        					  if (tokenIs(Keywords.OR) || tokenIs(Keywords.AND)) {
        						  logicalOpStr = m_token;
        						  
        						  break;
        					  }
        					  else {
        						  strBuff2.append(m_token);
        						  nextToken();
        					  }
        				  }

        				  xpathRStr = strBuff2.toString();
        			  }
        			  
        			  if ((m_token == null) && (xpathOpName != null)) {
        				  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
                		  
                		  m_sequenceIndexExpr = new XPathSequenceIndexExpr();
                		  
                		  m_sequenceIndexExpr.setLeft(xpathLStr);
                		  m_sequenceIndexExpr.setRight(xpathRStr);        		  
                		  m_sequenceIndexExpr.setOpStr(xpathOpName);
                		  m_sequenceIndexExpr.setPredicateExprStr(xpathPredicateExpr);
                		  
                          insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQ_INDEX_BINARY_EXPR);
                		  
                		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                  								      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

                		  return;
        			  }
        			  else if ((logicalOpStr != null) && (xpathOpName != null)) {
        				  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

        				  m_sequenceIndexExpr = new XPathSequenceIndexExpr();

        				  m_sequenceIndexExpr.setLeft(xpathLStr);
        				  m_sequenceIndexExpr.setRight(xpathRStr);        		  
        				  m_sequenceIndexExpr.setOpStr(xpathOpName);
        				  m_sequenceIndexExpr.setPredicateExprStr(xpathPredicateExpr);

        				  appendOp(2, OpCodes.XPath3OpCodes.OP_SEQ_INDEX_BINARY_EXPR);

        				  if ((Keywords.OR).equals(logicalOpStr)) {
        					  insertOp(opPos, 2, OpCodes.OP_OR);
        					  
        					  nextToken();
        				  }
        				  else if ((Keywords.AND).equals(logicalOpStr)) {
        					  insertOp(opPos, 2, OpCodes.OP_AND);
        					  
        					  nextToken();
        				  }
        				  
        				  StringBuffer strBuff = new StringBuffer();
        				  String str1 = null;
        				  
        				  while (m_token != null) {
        					  strBuff.append(m_token + " ");
        					  
        					  nextToken();
        				  }
        				  
        				  str1 = (strBuff.toString()).trim();
        				  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

        				  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        				  XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        				  xpathIdentityExpr.setXpathExprStr(str1);

        				  m_xpathIdentityExprList.add(xpathIdentityExpr);

        				  return; 
        			  }
        			  else {
        				  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        			  }
        		  }
        		  else {
        			  restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
        		  }        		          		  
        	  }
        	  else {        		          		          		  
        		  ObjectVector tokenQueue = m_ops.getTokenQueue();
               	  int size1 = m_ops.getTokenQueueSize();
               	  
               	  StringBuffer strBuff = new StringBuffer();
               	  
               	  boolean isXPathUnionIntersectParse = false;
               	  
               	  for (int idx2 = 0; idx2 < size1; idx2++) {
               		 String str1 = (tokenQueue.elementAt(idx2)).toString();               		 
               		 
               		 if ((Keywords.UNION).equals(str1) || "|".equals(str1) || (Keywords.INTERSECT).equals(str1)) {
               			isXPathUnionIntersectParse = true; 
               		 }
               		 
               		 strBuff.append(str1);
               	  }
               	  
               	  String str2 = strBuff.toString();
               	  str2 = str2.replaceAll("\\s*", "");
               	  
               	  String str3 = xpathLStr.replaceAll("\\s*", "");
               	  
               	  if (isXPathUnionIntersectParse && (str2.length() == str3.length())) {
               		  int length1 = xpathLStr.length();               		                 		  
               		  int idx = xpathLStr.lastIndexOf("/");
               		  boolean isXPathParseEagerCheck = false;
               		  
               		  if ((idx != -1) && (length1 > (idx + 1))) {
               			  String xpathPrefixStr = (xpathLStr.substring(0, idx)).trim();
               			  
               			  if (StringUtil.isStrHasBalancedParentheses(xpathPrefixStr, '(', ')') && 
               					                                                    xpathPrefixStr.startsWith("(") && 
               					                                                    xpathPrefixStr.endsWith(")")) {
               				 isXPathParseEagerCheck = true; 
               			  }
               		  }
               		  
               		  if (!isXPathParseEagerCheck) {
              		     idx = xpathLStr.indexOf("/");
              		  }

               		  if ((idx != -1) && (length1 > (idx + 1))) {
               			  String xpathPrefixStr = (xpathLStr.substring(0, idx)).trim();
               			  String xpathSuffixStr = (xpathLStr.substring(idx + 1)).trim();
               			  
               			  boolean isBalancedParens = false;
               			  
               			  if (StringUtil.isStrHasBalancedParentheses(xpathPrefixStr, '(', ')')) {
               				 isBalancedParens = true;
               			  }
               			  
               			  if (isBalancedParens && xpathPrefixStr.startsWith("(") && xpathPrefixStr.endsWith(")")) {
               				  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

               				  m_xpathSequenceConstructor = new XPathSequenceConstructor();                 
               				  m_xpathSequenceConstructor.setXPathPrefixStr(xpathPrefixStr);  
               				  m_xpathSequenceConstructor.setXPathSuffixStr(xpathSuffixStr);

               				  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);                                                

               				  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
               						                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

               				  return;
               			  }               			  
               		  }
               		  
               		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        	      }
               	  else {
            	      restoreTokenQueueXPathParsePos(prevTokenQueuePos);
               	  }
        	   }        	          	  
          }
                    
          if (isSquareArrayConstructor) {
        	  /**
        	   * XPath parse for general comparison (i.e, =, !=, <, <=, >, >=)
        	   * between an xdm array on lhs and another appropriate XPath
        	   * operand on rhs.
        	   */        	  
        	  boolean result = xpathParseLiteralArrayCmp(prevTokenQueuePos);        	  
        	  
        	  if (result) {
        		 return; 
        	  }
          }
          else if (isSequenceConstructor) {
        	  /**
        	   * XPath parse for general comparison (i.e, =, !=, <, <=, >, >=) between
        	   * an XPath expression (which is either 'for', 'let', 'some', 'every', 'if')
        	   * on lhs and another XPath operand on rhs (like a literal array, literal
        	   * sequence or another appropriate XPath expression).
        	   */
        	  if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET) || tokenIs(Keywords.SOME) || tokenIs(Keywords.EVERY) || tokenIs(Keywords.IF)) {
        		  boolean result = xpathParseExprSingleLiteralSeqCmp(prevTokenQueuePos);        	  
        		  
        		  if (result) {
        			  return; 
        		  }
        	  }
        	  else {
        		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        	  }
          }
        	  
          List<String> seqOrArrayXPathItems = new ArrayList<String>();
          
          while (m_token != null) {                            
              xpathParseLiteralSequenceExpr(isSequenceConstructor, isSquareArrayConstructor, isCurlyArrayConstructor,
					                                                                                             seqOrArrayXPathItems);                            
          }
          
          /**
           * Handle, XPath literal sequence constructor expression
           * like (a,b)[1] i.e, a literal sequence constructor
           * followed by an index accessor. An index accessor here
           * can be a variable reference as well.
           */
          int listSize = seqOrArrayXPathItems.size();
          
          // For e.g, for the XPath expression (a,b)[p] this 
          // string variable will have value "p".
          String sequencePredicateExpr = null; 
        		  
          if (listSize > 1) {
             String listLastItemStr = seqOrArrayXPathItems.get(listSize - 1);
             int idx1 = listLastItemStr.indexOf(')');
             int idx2 = listLastItemStr.indexOf('[');         	          	 
             
             if ((idx1 >= 0) && (idx2 >= 0) && (idx2 == (idx1 + 1))) {
            	ObjectVector tokenQueue = m_ops.getTokenQueue();
             	int tokenQueueSize = m_ops.getTokenQueueSize();
             	String tokenQueueLastItemStr = (tokenQueue.elementAt(tokenQueueSize - 1)).toString();             	
            	
             	if ("]".equals(tokenQueueLastItemStr)) {
            	   sequencePredicateExpr = listLastItemStr.substring(idx2 + 1);
            	   listLastItemStr = listLastItemStr.substring(0, idx1);
            	   seqOrArrayXPathItems.set(listSize - 1, listLastItemStr);
            	}
             }
          }
          
          boolean isXPathParseOkToProceed = true;
	  
          // We verify here that, each XPath string within the list 
          // 'xpathExprParts' has balanced parentheses pairs.
          int size2 = seqOrArrayXPathItems.size();
          
          for (int idx = 0; idx < size2; idx++) {
             String seqOrArrayMemberXPathExprStr = seqOrArrayXPathItems.get(idx);
             char lParenChar = '(';
             char rParenChar = ')';
             
             if (isSequenceConstructor) {
            	 lParenChar = '(';
            	 rParenChar = ')';
             }
             else if (isSquareArrayConstructor) {
            	 lParenChar = '[';
            	 rParenChar = ']'; 
             }
             else if (isCurlyArrayConstructor) {
            	 lParenChar = '{';
            	 rParenChar = '}'; 
             }
             
             boolean isStrBalancedParens = StringUtil.isStrHasBalancedParentheses(seqOrArrayMemberXPathExprStr, lParenChar, rParenChar);
             
             if (!isStrBalancedParens) {
                isXPathParseOkToProceed = false;
                
                break;
             }
          }
                    
	      if (isXPathParseOkToProceed && isSequenceConstructor) { 
	    	 if (seqOrArrayXPathItems.size() > 1) {
	    		 // An XPath literal sequence constructor expression can 
	    		 // create an xdm sequence having at-least two values.
	    		 isXPathParseOkToProceed = true; 
	    	 }
	    	 else {
	    		 String xpathExprStr = seqOrArrayXPathItems.get(0);
	    		 
	    		 if (xpathExprStr.startsWith(Keywords.FOR) || xpathExprStr.startsWith(Keywords.LET) || 
	    				                                      xpathExprStr.startsWith(Keywords.SOME) || 
	    				                                      xpathExprStr.startsWith(Keywords.EVERY) || 
	    				                                      xpathExprStr.startsWith(Keywords.IF)) {
	    			 // XPath parse for expressions like (for ...). i.e, XPath 'for' 
	    			 // and other such expressions contained within '(' & ')'.
	    			 isXPathParseOkToProceed = true; 
	    		 }
	    		 else if (seqOrArrayXPathItems.size() == 1) {
	    			 String str1 = seqOrArrayXPathItems.get(0);
	    			 
	    			 if (!(str1.startsWith("[") && str1.endsWith("]"))) {
	    				isXPathParseOkToProceed = false; 
	    			 }
	    		 }
	    		 else {
	    			 isXPathParseOkToProceed = false;
	    		 }
	    	 }
	      }
	      
	      String xpathPrefixStr = null;
	      String xpathSuffixStr = null;	      
	      boolean trailProcessingReq = false;
	      
	      if (!isXPathParseOkToProceed) {
	    	 // XPath parse for expressions like (p,q)/*, (p,q)/*/a etc 
	    	 
	    	 // Construct an XPath original expression string from token queue
	    	 StringBuffer strBuff2 = new StringBuffer();
	    	 
	    	 ObjectVector tokenQueue = m_ops.getTokenQueue();
          	 int tokenQueueSize = m_ops.getTokenQueueSize();
          	 
          	 for (int idx = 0; idx < tokenQueueSize; idx++) {
          		String str1 = (tokenQueue.elementAt(idx)).toString();
          		strBuff2.append(str1);
          	 }
          	 
          	 String xpathExprStr = strBuff2.toString();
          	 int idx = xpathExprStr.indexOf('/');
          	 
          	 if (idx > 0) {
          		xpathPrefixStr = xpathExprStr.substring(0, idx);
          		xpathSuffixStr = xpathExprStr.substring(idx + 1);
          		
          		if ((xpathPrefixStr != null) && xpathPrefixStr.startsWith("(") && xpathPrefixStr.endsWith(")")) {
          		   trailProcessingReq = true;
          		}
          	 }
	      }
	      
	      if (trailProcessingReq && (seqOrArrayXPathItems.size() >= 2)) {
	    	 String lastItemStr = seqOrArrayXPathItems.get(listSize - 1);
	    	 String str1 = lastItemStr.substring(0, lastItemStr.indexOf(')'));
	    	 seqOrArrayXPathItems.set(listSize - 1, str1);	    	 
	    	 isXPathParseOkToProceed = true;
	      }
                             
          if (isXPathParseOkToProceed) {
              int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
              
              nextToken();
              
              if (isSquareArrayConstructor || isCurlyArrayConstructor) {
            	 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARRAY_CONSTRUCTOR_EXPR);
            	 
            	 m_xpathArrayConstructor = new XPathArrayConstructor();            	 
            	 m_xpathArrayConstructor.setArrayConstructorXPathParts(seqOrArrayXPathItems);
              }
              else {
                 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
                 
                 m_xpathSequenceConstructor = new XPathSequenceConstructor();                 
                 m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);  
                 m_xpathSequenceConstructor.setXPathPredicateExpr(sequencePredicateExpr);
                 m_xpathSequenceConstructor.setXPathSuffixStr(xpathSuffixStr);
              }             
          }
          else {        	  
        	  int size1 = seqOrArrayXPathItems.size();
        	  List<String> strListCopy = new ArrayList<String>();
        	  boolean xpathIsArrowOp = false;
        	  String xpathArrowOpFuncRhsStr = null;
        	  
        	  for (int idx = 0; idx < size1; idx++) {
        		  String str1 = seqOrArrayXPathItems.get(idx);
        		  
        		  if (str1.contains(Keywords.XPATH_ARROW_OP)) {
        			  xpathIsArrowOp = true;        			
        			  int idx1 = str1.indexOf(Keywords.XPATH_ARROW_OP);
        			  String prefixStr1 = str1.substring(0, idx1);
        			  xpathArrowOpFuncRhsStr = str1.substring(idx1 + 3);
        			  int idx2 = prefixStr1.indexOf(')');
        			  prefixStr1 = prefixStr1.substring(0, idx2);
        			  strListCopy.add(prefixStr1);
        		  }
        		  else if (xpathArrowOpFuncRhsStr != null) {
        			  xpathArrowOpFuncRhsStr = (xpathArrowOpFuncRhsStr + "," + str1);  
        		  }
        		  else {
        			  strListCopy.add(str1); 
        		  }
        	  }
        	  
        	  if (xpathIsArrowOp) {        		  
        		  StringBuffer strBuff = new StringBuffer();
        		  
        		  int size3 = strListCopy.size();
        		  
        		  for (int idx = 0; idx < size3; idx++) {
        			  strBuff.append(strListCopy.get(idx));
        			  
        			  if (idx < (size3 - 1)) {
        				  strBuff.append(",");
        			  }
        		  }

        		  String xpathArrowOpFuncLhsStr = strBuff.toString();
        		  xpathArrowOpFuncLhsStr = "(" + xpathArrowOpFuncLhsStr + ")";

        		  xpathArrowOpFuncRhsStr += ")";

        		  int idx = xpathArrowOpFuncRhsStr.indexOf("(");
        		  String strA = xpathArrowOpFuncRhsStr.substring(0, idx + 1);
        		          		  
        		  String xpathArrowOpFuncEffectiveLhsStr = null;        		  
        		  
        		  if (xpathArrowOpFuncLhsStr.startsWith("(") && xpathArrowOpFuncLhsStr.endsWith(")")) {
        			 if (xpathArrowOpFuncLhsStr.contains(",")) {
        				 xpathArrowOpFuncEffectiveLhsStr = xpathArrowOpFuncLhsStr;  
        			 }
        			 else if (xpathArrowOpFuncLhsStr.contains(Keywords.FOR)) {
        				 xpathArrowOpFuncEffectiveLhsStr = xpathArrowOpFuncLhsStr.substring(1, (xpathArrowOpFuncLhsStr.length() - 1));
        			 }
        		  }

        		  if (xpathArrowOpFuncEffectiveLhsStr != null) {
        			  String xpathArrowOpEffectiveStr = (strA + xpathArrowOpFuncEffectiveLhsStr);
        			  String strB = xpathArrowOpFuncRhsStr.substring(idx + 1);
        			  
        			  if (strB.equals(")")) {
            			  xpathArrowOpEffectiveStr += ")"; 
            		  }
            		  else {
            			  xpathArrowOpEffectiveStr += ("," + strB);  
            		  }
        			  
                      int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
        			  
        			  appendOp(2, OpCodes.XPath3OpCodes.OP_FUNCTION2);
        			  
        			  m_xpathFunctionCall2 = new XPathFunctionCall2();        			  
        			  m_xpathFunctionCall2.setFuncCallExpr(xpathArrowOpEffectiveStr);
        			  
        			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                              								      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

        			  return;
        		  }        		          		  
        	  }        	  
        	  
        	  if (m_isSequenceOperand) {
        		  m_isSequenceOperand = false; 
        	  }
        	  else {
        		  // Resume XPath parse, using the same token queue
               	  m_queueMark = 0;
        		  nextToken();       		  
        		  
        		  xpathParseSequenceGeneralCmp();
        		  
        		  return;
        	  }
          }
      }
	  else if (m_isXPathExprBeginParse && tokenIs("(") && (lookahead(Keywords.TO, 2) || lookahead(Keywords.TO, 3))) {
		  // XPath parse for expression like '(a to b) => function()'
		  
		  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
		  
		  nextToken();
		  
	      appendOp(2, OpCodes.OP_GROUP);     
	      
	      Expr();
	      consumeExpected(')');
	      
	      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
	    	                                          m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
	      
	      if (tokenIs(Keywords.XPATH_ARROW_OP)) {	    	  
	          consumeExpected(Keywords.XPATH_ARROW_OP);

	          insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);
	          
	          FunctionCall();
	          
	          if (m_token != null) {
	        	 m_arrowOpRemainingXPathExprStr = "";  
	          }
	          
	          while (m_token != null) {
	        	 m_arrowOpRemainingXPathExprStr += m_token;
	        	 nextToken();
	          }
	      }
	  }
	  else if (m_isSequenceTypeXPathExpr) {
		  m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false); 
	  }
      else if (m_isXPathExprBeginParse && tokenIs(Keywords.MAP)) {
    	  // XPath parse for map expression string
    	  
    	  int opPos1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
     	  
     	  nextToken();
     	  
     	  insertOp(opPos1, 2, OpCodes.XPath3OpCodes.OP_MAP_CONSTRUCTOR_EXPR);

     	  m_xpathMapConstructor = new XPathMapConstructor();
     	  
     	  Map<String, String> nativeMapObj = new HashMap<String, String>();                    

     	  consumeExpected('{');
     	  
     	  if (tokenIs('}')) {
     		 nextToken();
     	  }

     	  while (m_token != null) {
     		  String mapEntryKeyXpathExprStr = null;
     		  
     		  boolean isXpathTokenLiteral = false;
     		  
     		  int idx = (m_token.length() - 1);
     		  char chr1 = m_tokenChar;
     		  char chr2 = m_token.charAt(idx);

     		  if (((chr1 == '\"') && (chr2 == '\"')) || ((chr1 == '\'') && (chr2 == '\'')))
     		  {	
     			 isXpathTokenLiteral = true;
     		  }
     		  
     		  if (!isXpathTokenLiteral && isNumericLiteral(m_token)) {
     			 isXpathTokenLiteral = true;
     		  }
     		  
     		  if (tokenIs('$') && lookahead(':', 2)) {
     			 // An XPath variable reference is an xdm map key
     			  
     			 mapEntryKeyXpathExprStr = m_token;
     			 nextToken();
     			 mapEntryKeyXpathExprStr += m_token;
    		     nextToken();
    		     consumeExpected(':');
     		  }
     		  else if (!isXpathTokenLiteral && (lookahead('(', 1) || (lookahead(':', 1) && !lookahead(Keywords.FUNCTION, 2) 
     				                                                                       && lookahead('(', 3)))) {
     			 // An XPath function call expression is an xdm map key
     			  
     			 StringBuffer strBuff = new StringBuffer();
     			 String str1 = null;
     			 
     			 boolean isXPathExprOk = false;
     			 
     			 while (m_token != null) {
     				strBuff.append(m_token + " ");
     				str1 = (strBuff.toString()).trim(); 
     				
     				if (tokenIs(')') && lookahead(':', 1) && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {     				        				   
     				   consumeExpected(')');
     				   
     				   isXPathExprOk = true;     				        				    
     				   
     				   break;
     				}
     				
     				nextToken();
     			 }
     			 
     			 if (isXPathExprOk) {
     				str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
     			    
     				mapEntryKeyXpathExprStr = str1;
     			    
     			    consumeExpected(':');
     			 }
     		  }
     		  else {
     		     mapEntryKeyXpathExprStr = m_token;
     		     nextToken();
     		     consumeExpected(':');
     		  }
     		  
     		  String mapEntryValueXPathExprStr = null;
     		  
     		  if (tokenIs(Keywords.MAP)) {
     			  // There's likely an XPath map constructor here, 
     			  // within this xdm map.
     			  
     			  mapEntryValueXPathExprStr = getXPathMapConstructorStrValue();
     		  }
     		  else if (tokenIs('[')) {
     			  // There's likely an XPath square array constructor here, 
     			  // within this xdm map.
     			  
     			  mapEntryValueXPathExprStr = getXPathArrayConstructorStrValue(true); 
     		  }
     		  else if (tokenIs('(')) {
    			  // There's likely an XPath literal sequence here, 
     			  // within this xdm map.
     			  
    			  mapEntryValueXPathExprStr = getXPathSequenceConstructorStrValue();
    		  }
     		  else if (tokenIs(Keywords.ARRAY) && lookahead('{', 1)) {
     			  // There's likely an XPath curly array constructor here, 
     			  // within this xdm map.
     			  
     			  mapEntryValueXPathExprStr = getXPathArrayConstructorStrValue(false); 
     		  }
     		  else if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI)) {
     			  mapEntryValueXPathExprStr = m_token;
				  nextToken();
     			  
				  while (!(tokenIs(',') || tokenIs('}'))) {     					  
     				  mapEntryValueXPathExprStr += m_token;
     				  nextToken();     				       				  
     			  } 
     		  }
     		  else if (tokenIs(Keywords.FUNCTION) && lookahead('(', 1)) {
     			  mapEntryValueXPathExprStr = "";
     			  mapEntryValueXPathExprStr += (m_token + " ");
				  nextToken();
				  
				  while (!tokenIs('}') && (m_token != null)){
					 mapEntryValueXPathExprStr += (m_token + " ");
					 
					 if (mapEntryValueXPathExprStr.contains("{") && mapEntryValueXPathExprStr.contains("}") 
							                                                              && StringUtil.isStrHasBalancedParentheses(mapEntryValueXPathExprStr, '{', '}')) {
						break;
					 }					 					 
					 
					 nextToken();
				  }
				  
				  mapEntryValueXPathExprStr += m_token;
				  mapEntryValueXPathExprStr = mapEntryValueXPathExprStr.replace(XMLConstants.W3C_XML_SCHEMA_NS_URI + " : ", 
						                                                                                          XMLConstants.W3C_XML_SCHEMA_NS_URI + ":"); 
				  consumeExpected('}');
     		  }
     		  else {
     			  // An xdm map entry value here is a simple value (i.e, not an array, or 
     			  // map).
     			  
     			  if (!tokenIs('(')) {
     				  mapEntryValueXPathExprStr = m_token;
     				  nextToken();
     				  
     				  while (!(tokenIs(',') || tokenIs('}'))) {     					  
     					  mapEntryValueXPathExprStr += m_token;
     					  nextToken();
     				  }
     			  }
     			  else {
     				 mapEntryValueXPathExprStr = m_token;
    				 nextToken();
    				 
    				 while (!tokenIs(')')) {
    					mapEntryValueXPathExprStr += m_token;    					
    					nextToken(); 
    				 }
    				 
    				 mapEntryValueXPathExprStr += m_token;
    				 nextToken();
     			  }
     		  }
     		  
     		  nativeMapObj.put(mapEntryKeyXpathExprStr, mapEntryValueXPathExprStr);
     		  
     		  if (tokenIs(',')) {
     			  consumeExpected(','); 
     		  }
     		  else if (tokenIs(']')) {
     			  consumeExpected(']');
     			  
     			  if (tokenIs(',')) {
     				  consumeExpected(','); 
     			  }
     			  else if (tokenIs('}')) {
     				  consumeExpected('}');
     				  
     				  break;
     			  }
     		  }
     		  else if (tokenIs('}')) {
     			  consumeExpected('}');
     			  
     			  break;
     		  }
     	  }

     	  m_xpathMapConstructor.setNativeMap(nativeMapObj);     	       	  

     	  if (tokenIs(Keywords.XPATH_ARROW_OP)) {
     		  consumeExpected(Keywords.XPATH_ARROW_OP);

     		  StringBuffer strBuff = new StringBuffer();
     		  
     		  while (m_token != null) {
     			  strBuff.append(m_token);     			
     			  nextToken();
     		  }

     		  m_xpathMapConstructor.setSuffixFuncStr(strBuff.toString());
     	  }
     	  
     	  m_ops.setOp(opPos1 + XPathOpMap.MAPINDEX_LENGTH,
                                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos1);
      }
      else if (lookahead(':', 1)) {    	  
    	 // XPath parse for named function reference, for XPath built-in 
    	 // functions & stylesheet functions    	  
    	 
    	 int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
         
         xpathParseNamedFuncRefNsQual(opPos);
	  }
	  else if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {	    	
	     // XPath parse for named function reference, for XPath built-in functions
		  
	     int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
	     
	     if (lookahead(Keywords.INSTANCE, 1)) {	     	    	 	    	 	    	 	    	 
	    	 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

     		 XPath3IdentityExpr xpathIdentityExpr1 = new XPath3IdentityExpr();        					         					         					 
     		 xpathIdentityExpr1.setXpathExprStr(m_token);

     		 m_xpathIdentityExprList.add(xpathIdentityExpr1);
     		 
     		 nextToken();
     		 
     		 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_INSTANCE_OF);
     		 
     		 consumeExpected(Keywords.INSTANCE);
	    	 consumeExpected(Keywords.OF);
	    	 
	    	 StringBuffer strBuff = new StringBuffer();
	    	 String str1 = null;
	    	 
	    	 while (m_token != null) {
	    	    strBuff.append(m_token + " ");	    	    
	    	    
	    	    nextToken();
	    	 }
	    	 
	    	 str1 = (strBuff.toString()).trim();
	    	 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
	    	 
	    	 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

     		 XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
     		 xpathIdentityExpr2.setXpathExprStr(str1);
     		 xpathIdentityExpr2.setIsSequenceType(true);

     		 m_xpathIdentityExprList.add(xpathIdentityExpr2);
	     }
	     else {
	    	 xpathParseNamedFuncRefWithoutNsQual(opPos);

	    	 if (tokenIs(Keywords.PLUS) || tokenIs(Keywords.MINUS) || tokenIs(Keywords.MULT) || 
	    			                                         tokenIs(Keywords.DIV) || tokenIs(Keywords.IDIV) || tokenIs(Keywords.MOD)) {
	    		 error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ m_token, "first" });
	    	 }
	     }
	  }
	  else if (m_isXPathExprBeginParse && tokenIs('.') && lookahead('[', 1)) {		 
         int opPos1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);     	  
     	 
         nextToken();
     	 
     	 insertOp(opPos1, 2, OpCodes.XPath3OpCodes.OP_CONTEXT_ITEM_WITH_PREDICATE);
     	 
		 m_xpathContextItemWithPredicate = new XPathContextItemWithPredicate();
		 
		 consumeExpected('[');
		 StringBuffer xpathPredicateSuffixStrBuff = new StringBuffer();
		 
		 boolean fl1 = false;
		 
		 while (m_token != null) {
			 if (!tokenIs(']')) {
			    xpathPredicateSuffixStrBuff.append(m_token + " ");
			    nextToken();
			 }
			 else {
				fl1 = true;
				consumeExpected(']');
				
			    break;	 
			 }
		 }
		 
		 if (!fl1) {
			 error(XPATHErrorResources.ER_EXPECTED_CLOSING_SQUARE_BRACKET, new Object[]{ }); 
		 }
		 		 		 
		 String xpathPredicateSuffixStr = (xpathPredicateSuffixStrBuff.toString()).trim();
		 int idx = xpathPredicateSuffixStr.indexOf(XMLConstants.W3C_XML_SCHEMA_NS_URI + " :");
         
		 if (idx > -1) {
        	 String prefixStr = xpathPredicateSuffixStr.substring(0, idx);
        	 String suffixStr = xpathPredicateSuffixStr.substring(idx);
        	 suffixStr = suffixStr.replace(" ", "");
        	 xpathPredicateSuffixStr = prefixStr + suffixStr;  
         }
		 
		 m_xpathContextItemWithPredicate.setXPathPredicateSuffixExpr(xpathPredicateSuffixStr);		 
		 m_xpathContextItemWithPredicate.setContextItemChar('.');
		 
		 m_ops.setOp(opPos1 + XPathOpMap.MAPINDEX_LENGTH,
                  								      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos1);
		 
	  }
	  else if (tokenIs('?')) {
		  // A function argument placeholder, for a function call partial 
		  // function application.
		  
		  // This is also used for, XPath map and array unary lookup expressions
		  // (e.g, ?keyName, with an XPath context item as map or array)

		  int opPos1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

		  appendOp(2, OpCodes.XPath3OpCodes.OP_FUNC_ARG_PLACEHOLDER);

		  consumeExpected('?');		  

		  FuncArgPlaceholder funcArgPlaceholder = new FuncArgPlaceholder();
		  
		  if (m_token != null) {
			  List<String> argList = new ArrayList<>();
			  argList.add(m_token);
			  
			  nextToken();

			  XPathDynamicFunctionCall xpathDynamicFunctionCall = new XPathDynamicFunctionCall();
			  xpathDynamicFunctionCall.setFuncRefVarName(Constants.UNARY_LOOKUP_MAP_ARRAY);
			  xpathDynamicFunctionCall.setIsFromUnaryLookupEvaluation(true);
			  xpathDynamicFunctionCall.setArgList(argList);
			  
			  funcArgPlaceholder.setXPathDynamicFunctionCall(xpathDynamicFunctionCall);
		  }
		  
		  m_funcArgPlaceHolderList.add(funcArgPlaceholder);
		  
		  if (m_token != null) {
			 EqualityExpr(-1); 
		  }
		  		  
		  m_ops.setOp(opPos1 + XPathOpMap.MAPINDEX_LENGTH,
				                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos1);
	  }
      else if ((lookahead(Keywords.PLUS, 1) || lookahead(Keywords.MINUS, 1) || lookahead(Keywords.MULT, 1) || lookahead(Keywords.IDIV, 1) || 
    			                                                               lookahead(Keywords.DIV, 1) || lookahead(Keywords.MOD, 1) || 
    			                                                               lookahead(Keywords.VC_EQ, 1) || lookahead(Keywords.VC_NE, 1) || lookahead(Keywords.VC_LT, 1) || 
    			                                                               lookahead(Keywords.VC_GT, 1) || lookahead(Keywords.VC_LE, 1) || lookahead(Keywords.VC_GE, 1)) && 
    			                                                               lookahead('(', 2) && (lookahead(Keywords.IF, 3) || lookahead(Keywords.SOME, 3) || 
    			                                                               lookahead(Keywords.EVERY, 3) || lookahead(Keywords.LET, 3) || lookahead(Keywords.FOR, 3))) {
    		 
    		int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    		 
    		String lStr = m_token;    		    		
    		nextToken();    		
    		String xpathOpStr = m_token;     				
    		nextToken();
    		nextToken();    		
    		
    		StringBuffer strBuff = new StringBuffer();
    		
    		String rStr = null;
    		
    		while (m_token != null) {
    		   strBuff.append(m_token + " ");
    		   
    		   nextToken();
    		}
    		
    		rStr = (strBuff.toString()).trim();
    		
    		rStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(rStr);
    		
    		m_queueMark--;
    		nextToken();
    		consumeExpected(')');
    		
    		rStr = rStr.substring(0, rStr.length() - 1);    		    		

    		m_sequenceBinaryOpExpr = new XPathSequenceBinaryOpExpr();        		  

    		m_sequenceBinaryOpExpr.setLeftStr(lStr);
    		m_sequenceBinaryOpExpr.setRightStr(rStr);
    		m_sequenceBinaryOpExpr.setXPathOpStr(xpathOpStr);

    		insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQ_BINARY_EXPR);

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);    	      		             
      }
      else if (m_isXPathExprBeginParse && tokenIs(Keywords.FUNCTION)) {
    	  appendOp(2, OpCodes.XPath3OpCodes.OP_INLINE_FUNCTION);
          
          XPathInlineFunction xpathInlineFunc = xpathParseInlineFunctionExpr();
          
          m_xpath_inlineFuncStack.push(xpathInlineFunc);
      }
      else {
    	  if (tokenIs(Keywords.RETURN)) {
    		 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });
    	  }
    	  
    	  if (tokenIs('.')) {
    		 TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    		  
    		 nextToken();
    		 
    		 if ((m_token != null) && isNumericLiteral(m_token)) {
    		    error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });
    		 } 
    		 
    		 restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    	  }
    	  
    	  ExprSingle();
      }
  }

 /**
   * Method definition, for XPath parse for literal array comparison, 
   * with another xdm value using XPath general comparison operators.
   * 
   * This method, supports XPath parse for expressions like: 
   *   
   *   [...] OP xpath_expr
   *   
   *   OP := '=' | != | '<' | <= | '>' | >= 
   * 
   * @param prevTokenQueuePos						The current XPath parse, token 
   *                                                    queue scan state.
   * @return											Boolean result true or false
   * @throws TransformerException
   */
  private boolean xpathParseLiteralArrayCmp(TokenQueuePosition prevTokenQueuePos) 
		                                                                               throws TransformerException {
	
	  boolean result = false;

	  List<String> arrComparisonXpathLhs = new ArrayList<String>();        	          	          	  

	  StringBuffer arrItemXPathStrBuff = new StringBuffer();
	  
	  while (!(tokenIs(']') || (m_token == null))) {
		  while (!(tokenIs(',') || tokenIs(']') || (m_token == null))) {
			  arrItemXPathStrBuff.append(m_token);
			  nextToken();
		  }

		  if (tokenIs(',')) {
			  nextToken();
			  arrComparisonXpathLhs.add(arrItemXPathStrBuff.toString());
			  
			  arrItemXPathStrBuff = new StringBuffer(); 
			  
			  continue;
		  }

		  if (tokenIs(']')) {
			  nextToken();
			  arrComparisonXpathLhs.add(arrItemXPathStrBuff.toString());
			  
			  break; 
		  }        		  
	  }

	  if (m_token != null) {
		  m_xpathArrayComparison = new XPathArrayComparison();        		         		 

		  boolean isXPathGeneralCmp = isXPathParseRelnGeneralCmpRhs(m_xpathArrayComparison);

		  if (isXPathGeneralCmp) {            		 
			  List<String> xpathExprPartsRhs = xpathParseGeneralComparisonRhs();

			  m_xpathArrayComparison.setArrayConstructorXPathLhs(arrComparisonXpathLhs);
			  m_xpathArrayComparison.setSeqArrConstructorXPathRhs(xpathExprPartsRhs);

			  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

			  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARRAY_COMPARISON);

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
					  								      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

			  result = true;
		  }
		  else {            		 
			  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
		  }
	  }
	  else {        		 
		  restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
	  }

	  return result;
  }
  
  /**
   * Method definition, for XPath parse for literal sequence comparison, 
   * with another xdm value using XPath general comparison operators.
   * 
   * This method, supports XPath parse for expressions like: 
   *   
   *   (for ...) OP xpath_expr
   *   (let ...) OP xpath_expr
   *   (some ...) OP xpath_expr
   *   (every ...) OP xpath_expr
   *   (if ...) OP xpath_expr
   *   
   *   OP := '=' | != | '<' | <= | '>' | >= 
   * 
   * @param prevTokenQueuePos						The current XPath parse, token 
   *                                                    queue scan state.
   * @return											Boolean result true or false
   * @throws TransformerException
   */
  private boolean xpathParseExprSingleLiteralSeqCmp(TokenQueuePosition prevTokenQueuePos)
			                                                                             throws TransformerException {
		
	  boolean result = false;

	  StringBuffer strBuff = new StringBuffer();
	  
	  String xpathExprLhs = null;

	  strBuff.append(m_token);

	  boolean xpathLetExpr = false;
	  
	  if (tokenIs(Keywords.LET)) {
		  xpathLetExpr = true; 
	  }

	  nextToken();

	  while (!isXPathGeneralComparison() && (m_token != null)) {
		  if (xpathLetExpr && tokenIs(":") && lookahead('=', 1)) {
			  strBuff.append(m_token);
		  }
		  else {
			  strBuff.append(m_token + " "); 
		  }
		  nextToken(); 
	  }

	  if (tokenIs(')')) {
		  consumeExpected(')');        		    
		  xpathExprLhs = (strBuff.toString()).trim();         		 
	  }
	  else {
		  restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
	  }

	  if (m_token != null) {
		  m_xpath3ExprSingleComparison = new XPathExprSingleComparison();        		  
		  m_xpath3ExprSingleComparison.setXPathExprLhs(xpathExprLhs);

		  boolean isXPathGeneralCmp = isXPathParseRelnGeneralCmpRhs(m_xpath3ExprSingleComparison);

		  if (isXPathGeneralCmp) {        			 
			  List<String> xpathExprPartsRhs = xpathParseGeneralComparisonRhs();

			  m_xpath3ExprSingleComparison.setSeqArrConstructorXPathRhs(xpathExprPartsRhs);

			  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

			  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_EXPR_SINGLE_COMPARISON_XPATH3);

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
					                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

			  result = true;
		  }
		  else {            		 
			  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
		  }  
	  }
	  else {
		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
	  }

	  return result;
  }
  
  /**
   * Method definition, to parse an XPath empty literal 
   * sequence.
   * @throws TransformerException 
   */
  private void xpathParseEmptyLiteralSequence() throws TransformerException {	  
	  
	  List<String> seqOrArrayXPathItems = new ArrayList<String>();

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  consumeExpected(')');                            

	  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

	  seqOrArrayXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

	  m_xpathSequenceConstructor = new XPathSequenceConstructor();              
	  m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);

	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
			                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   * Method definition, to parse an XPath empty literal 
   * array.
   */
  private void xpathParseEmptyLiteralArray() {	  
	  
	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  nextToken();                            

	  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARRAY_CONSTRUCTOR_EXPR);

	  m_xpathArrayConstructor = new XPathArrayConstructor();             
	  m_xpathArrayConstructor.setIsEmptyArray(true);

	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
			                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   * Method definition, to support XPath parse for rhs of general
   * comparison operator (i.e, =, !=, <, <=, >, >=).
   * 
   * @return									  List of XPath expression string
   * @throws TransformerException
   */
  private List<String> xpathParseGeneralComparisonRhs() throws TransformerException {
	
	  List<String> xpathExprPartsRhs = new ArrayList<String>();

	  if (tokenIs('[')) {
		  // An XPath rhs operand is a literal array constructor		  
		  consumeExpected('[');
		  
		  StringBuffer seqArrItemXPathStrBuff = new StringBuffer();
		  
		  while (m_token != null) {
			  if (tokenIs(']')) {				  
				  if (seqArrItemXPathStrBuff.length() > 0) {
					  xpathExprPartsRhs.add(seqArrItemXPathStrBuff.toString());
				  }
				  
				  consumeExpected(']');            					 
			  }
			  else if (tokenIs(',')) {            					 
				  xpathExprPartsRhs.add(seqArrItemXPathStrBuff.toString());
				  
				  nextToken();
				  
				  seqArrItemXPathStrBuff = new StringBuffer();
			  }
			  else {
				  seqArrItemXPathStrBuff.append(m_token);
				  
				  nextToken(); 
			  }            				 
		  }
	  }
	  else {
		  // An XPath rhs operand XPath expression
		  StringBuffer seqArrItemXPathStrBuff = new StringBuffer();
		  
		  while (m_token != null) {
			  seqArrItemXPathStrBuff.append(m_token);
			  nextToken(); 
		  }
		  xpathExprPartsRhs.add(seqArrItemXPathStrBuff.toString());
	  }

	  return xpathExprPartsRhs;
  }
  
  /**
   * Method definition to check, which XPath general comparison
   * operator occurs, after XPath parse for rhs which can be 
   * XPathArrayComparison or XPath3ExprSingleComparison.
   * 
   * @param expr						 An XPath expression which is either
   *                                     XPathArrayComparison or XPath3ExprSingleComparison.  
   * @return							 Boolean value indicating true or false
   */
  private boolean isXPathParseRelnGeneralCmpRhs(Expression expr) {
	  
	  boolean result = false;
	  
	  boolean isXPathArrayComparison = false;
	  
	  if (expr instanceof XPathArrayComparison) {
		  isXPathArrayComparison = true; 
	  }
	  
	  if (tokenIs('=')) {		  
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_EQUALS); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_EQUALS);  
		  }
		  
		  nextToken();		  
		  result = true;
	  }
	  else if (tokenIs('!') && lookahead('=', 1)) {		   
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_NOTEQUALS); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_NOTEQUALS);  
		  }
		  
		  nextToken();
		  nextToken();		  
		  result = true;
	  }
	  else if (tokenIs('<') && lookahead('=', 1)) {		  
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_LTE); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_LTE);  
		  }
		  
		  nextToken();
		  nextToken();
		  
		  result = true;
	  }
	  else if (tokenIs('<')) {		  
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_LT); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_LT);  
		  }
		  
		  nextToken();		  
		  result = true;
	  }
	  else if (tokenIs('>') && lookahead('=', 1)) {		  
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_GTE); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_GTE);  
		  }
		  
		  nextToken();
		  nextToken();
		  
		  result = true;
	  }
	  else if (tokenIs('>')) {		  
		  if (isXPathArrayComparison) {
			  m_xpathArrayComparison.setComparisonOpCode(OpCodes.OP_GT); 
		  }
		  else {
			  m_xpath3ExprSingleComparison.setComparisonOpCode(OpCodes.OP_GT);  
		  }
		  
		  nextToken();
		  
		  result = true;
	  }
	  
	  return result;
  }

  /**
   * Method definition, to check whether the current & next parse 
   * token represents an XPath general comparison operator.
   * 
   * @return						Boolean true or false, indicating the
   *                                result of evaluation.
   */
  private boolean isXPathGeneralComparison() {
	  return (tokenIs(')') && lookahead('=', 1)) || 
			                    (tokenIs(')') && lookahead('!', 1) && lookahead('=', 2)) || 
			                    (tokenIs(')') && lookahead('<', 1) && lookahead('=', 2)) ||
			                    (tokenIs(')') && lookahead('<', 1)) ||
			                    (tokenIs(')') && lookahead('>', 1) && lookahead('=', 2)) ||
			                    (tokenIs(')') && lookahead('>', 1));
  }
  
  /**
   * This method definition checks whether, the supplied token 
   * string value starts with an XPath dynamic function call syntax.
   * 
   * @param tokenStr			    The supplied token string value 
   * @return                        Boolean true or false, indicating the 
   *                                result of evaluation.
   */
  private boolean isDfcBegin(String tokenStr) {
	  boolean result = false;
	  
	  if ((tokenStr != null) && (tokenStr.equals("$") && lookahead('(', 2))) {
		  result = true; 
	  }
	  
	  return result;
  }
  
  /**
   * Given a list of strings and left and right parentheses character definitions, 
   * find whether the concatenated string value of the supplied list contains balanced 
   * parenthesis pairs.
   * 
   * @param strList					The supplied list of strings
   * @param lParentType				Left parentheses character
   * @param rParenType              Right parentheses character
   * @return						Boolean true or false, indicating the 
   *                                result of evaluation.
   */
  private boolean isStrListHasBalancedParentheses(List<String> strList, char lParentType, char rParenType) {
	  
	  boolean result = false;
	  
	  StringBuffer strBuff = new StringBuffer();
	  
	  int strListSize = strList.size();
	  
	  if (strListSize > 0) {
		 for (int idx = 0; idx < strListSize; idx++) {
			strBuff.append(strList.get(idx)); 
		 }
		 
		 if (StringUtil.isStrHasBalancedParentheses(strBuff.toString(), '(', ')')) {
			 result = true; 
		 }
	  }
	  
	  return result;
  }

  /**
   * Check whether, there's beginning of a literal sequence constructor, 
   * or literal array constructor.
   */
  private boolean isLiteralSequenceOrArrayBegin() {
	  return tokenIs("(") || tokenIs("[") || (tokenIs(Keywords.ARRAY) && lookahead('{', 1));
  }

  /**
   *
   * ExprSingle  ::=  ForExpr
   *       | LetExpr
   *       | QuantifiedExpr
   *       | IfExpr 
   *       | OrExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void ExprSingle() throws javax.xml.transform.TransformerException
  {
      
	  m_isXPathExprBeginParse = false;
	  
	  boolean isTokenLowerCase = false;
	  
	  String tokenLowerCaseStr = m_token.toLowerCase();
	  
	  if (m_token.equals(tokenLowerCaseStr)) {
		 isTokenLowerCase = true;  
	  }
	  
	  if ((Keywords.FOR).equals(tokenLowerCaseStr) || (Keywords.LET).equals(tokenLowerCaseStr) 
			                                       || (Keywords.SOME).equals(tokenLowerCaseStr) 
			                                       || (Keywords.EVERY).equals(tokenLowerCaseStr)) {
		 // XPath expression error check that, keywords 
		 // cannot be with upper or mixed case.
		  
		 if (lookahead('$', 1) && !isTokenLowerCase) {
			error(XPATHErrorResources.ER_UNEXPECTED_TOKEN, new Object[]{ "$", m_token }); 
		 }
	  }
	  
	  if ((Keywords.IF).equals(tokenLowerCaseStr)) {
		 // XPath expression error check that, keywords 
		 // cannot be with upper or mixed case.
		  
		 if (lookahead('(', 1) && !isTokenLowerCase) {
			error(XPATHErrorResources.ER_UNEXPECTED_TOKEN, new Object[]{ "(", m_token }); 
		 } 
	  }
	        
      if (tokenIs(Keywords.FOR)) {
         String prevTokenStr = getTokenRelative(-2);
         
         XPathForExpr forExpr = xpathParseForExpr(prevTokenStr);
         m_forExprList.add(forExpr);
      }
      else if (tokenIs(Keywords.LET)) {
         String prevTokenStr = getTokenRelative(-2);
          
         XPathLetExpr letExpr = xpathParseLetExpr(prevTokenStr);
         m_letExprStack.push(letExpr);
      }
      else if (tokenIs(Keywords.SOME)) {
         String prevTokenStr = getTokenRelative(-2);
         
         m_quantifiedExpr = xpathParseQuantifiedExpr(prevTokenStr, XPathQuantifiedExpr.SOME);
      }
      else if (tokenIs(Keywords.EVERY)) {
         String prevTokenStr = getTokenRelative(-2);
         
         m_quantifiedExpr = xpathParseQuantifiedExpr(prevTokenStr, XPathQuantifiedExpr.EVERY);
      }
      else if (tokenIs(Keywords.IF)) {         
         m_ifExpr = xpathParseIfExpr();
      }
      else {    	     	  
         OrExpr();
      }
  }
  
  /**
   *  Get XPath map constructor's string value.
   */
  private String getXPathMapConstructorStrValue() throws TransformerException {
	 
	 String result = null;
	 
	 StringBuffer strBuff = new StringBuffer();
	 
	 strBuff.append(m_token);
	 
	 consumeExpected(Keywords.MAP);
	 
	 while (m_token != null) {
		if (tokenIs('}')) {
		   strBuff.append(m_token);
		   consumeExpected('}');
		   
		   if (getCharCount(strBuff.toString(), '{') == getCharCount(strBuff.toString(), '}')) {
			   break; 
		   }
		   else {
			   if (tokenIs(':')) {
				   strBuff.append(" " + m_token + " "); 
			   }
			   else {
				   strBuff.append(m_token);   
			   }
			   
			   nextToken(); 
		   }
		}
		else {
		   if (tokenIs(':')) {
			  strBuff.append(" " + m_token + " "); 
		   }
		   else {
			  strBuff.append(m_token);   
		   }
		   
		   nextToken();
		}			 
     }
	 
	 result = strBuff.toString(); 
	 
	 return result; 
  }
  
  /**
   *  Get XPath array constructor's string value.
   */
  private String getXPathArrayConstructorStrValue(boolean isSquareArrayCons) throws TransformerException {
	  
	 StringBuffer resultStrBuff = new StringBuffer();
	 
	 resultStrBuff.append(m_token);
	 
	 if (isSquareArrayCons) {
	    consumeExpected('[');
	 }
	 else {		 
		consumeExpected(Keywords.ARRAY);
		resultStrBuff.append(m_token);
		consumeExpected('{');
	 }
	 
	 while (m_token != null) {
		if (tokenIs(Keywords.MAP)) {
			String mapStrVal = getXPathMapConstructorStrValue();
			resultStrBuff.append(mapStrVal);
			resultStrBuff.append(m_token);
			nextToken();
		}
		else if (isSquareArrayCons && tokenIs(']')) {
		   resultStrBuff.append(m_token);
		   
		   if (getCharCount(resultStrBuff.toString(), '[') == getCharCount(resultStrBuff.toString(), ']')) {
		      break;
		   }
		   else {
			  nextToken(); 
		   }
		}
		else if (isSquareArrayCons && tokenIs(',')) {
		   if (getCharCount(resultStrBuff.toString(), '[') == getCharCount(resultStrBuff.toString(), ']')) {
			  break;
		   }
		   else {
			  resultStrBuff.append(m_token);
			  
			  nextToken();
		   }
		}
		else if (!isSquareArrayCons && tokenIs('}')) {
		   resultStrBuff.append(m_token);
		   
		   break;
		}		
		else {
		   resultStrBuff.append(m_token);
		   
		   nextToken();
		}			 
     }
	 
	 return resultStrBuff.toString(); 
  }
  
  /**
   *  Get XPath literal sequence constructor's string value.
   */
  private String getXPathSequenceConstructorStrValue() throws TransformerException {
	  
	 StringBuffer resultStrBuff = new StringBuffer();
	 
	 resultStrBuff.append(m_token);
	 
	 consumeExpected('(');
	 
	 while (m_token != null) {
		if (tokenIs(Keywords.MAP)) {
			String mapStrVal = getXPathMapConstructorStrValue();
			resultStrBuff.append(mapStrVal);
			resultStrBuff.append(m_token);
			nextToken();
		}
		else if (tokenIs(')')) {
		   resultStrBuff.append(m_token);
		   
		   if (getCharCount(resultStrBuff.toString(), '(') == getCharCount(resultStrBuff.toString(), ')')) {
			  consumeExpected(')');
			  
		      break;
		   }
		   else {
			  nextToken(); 
		   }
		}
		else if (tokenIs(',')) {
		   if (getCharCount(resultStrBuff.toString(), '(') == getCharCount(resultStrBuff.toString(), ')')) {
			  break;
		   }
		   else {
			  resultStrBuff.append(m_token);
			  nextToken();
		   }
		}
		else if (tokenIs(Keywords.TO)) {
		   resultStrBuff.append(" ");
		   resultStrBuff.append(m_token);
		   resultStrBuff.append(" ");
		   
		   nextToken();
		}
		else {
		   resultStrBuff.append(m_token);
		   nextToken();
		}			 
     }
	 
	 return resultStrBuff.toString(); 
  }
  
  /**
   * Get the count of specified character within a string.
   */
  private int getCharCount(String str, char c) {
	 
	 int result = 0;
	 
	 int size1 = str.length();
	 
	 for (int idx = 0; idx < size1; idx++) {
		if (str.charAt(idx) == c) {
		   result++;	
		}
	 }
	 
	 return result;
  }
  
  protected XPathForExpr xpathParseForExpr(String prevTokenStr) throws javax.xml.transform.TransformerException
  {
      int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
      
      nextToken();            
      
      if (tokenIs(Keywords.FOR)) {
    	 error(XPATHErrorResources.ER_FOR_EXPR_2, new Object[]{});
      }
      
      insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_FOR_EXPR);
      
      XPathForExpr xpathForExpr = new XPathForExpr();
      
      List<XPathForAndQuantifiedExprVarBinding> forExprVarBindingList = new  
                                                           ArrayList<XPathForAndQuantifiedExprVarBinding>();
      
      /**
       * Checking error for multiple 'return' statements from single
       * XPath 'for', 'let' expression. Count of number of keyword 
       * 'for', 'let' should be equal to number of keyword 'return'.
       */
            
      int x = 1, y = 0;
      
      TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      while (m_token != null) {
    	 if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET)) {
    	    x++; 
    	 }
    	 else if (tokenIs(Keywords.RETURN)) {
    		y++; 
    	 }
    	 
    	 nextToken();
      }
      
      if (x != y) {
    	 error(XPATHErrorResources.ER_FOR_EXPR_5, new Object[]{});  
      }
      
      restoreTokenQueueXPathParsePos(prevTokenQueuePos);
      
      // Checking error for, XPath 'for', 'let' expressions 
      // having multiple return statements at the same level.
      
      // Parentheses count
      x = 0;       
      
      // Sequential position for tokens 'for', 'let', 'return'
      y = 0;
      
      List<Integer> forLetIdxList = new ArrayList<Integer>();
      List<Integer> returnIdxList = new ArrayList<Integer>();
                  
      forLetIdxList.add(y);
      
      while (m_token != null) {
    	 y++;
    	 
    	 if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET)) {
    		forLetIdxList.add(y);	 
    	 }
    	 else if (tokenIs(Keywords.RETURN)) {
    		returnIdxList.add(y);
    	 }
    	 else if (tokenIs('(') || tokenIs(')')) {
    		x++; 
    	 }
    	 
    	 nextToken();
      }
      
      if (x == 0) { 
    	  // Checking error for, XPath 'for', 'let' expression 
    	  // with multiple return statements at the same level.
    	  
    	  // There must be at-least one 'return' statement 
    	  // before 'for', 'let'.
    	  
    	  int a = forLetIdxList.size();    	 
    	  int b = returnIdxList.size();

    	  boolean isXPathExprOk = false;

    	  if ((a > 1) && (b > 1)) {
    		  // Checking for, more than one XPath 'for', 'let' 
    		  // 'return' expressions.
    		  
    		  for (int idx = 0; idx < b; idx++) {
    			  int p = returnIdxList.get(idx);

    			  for (int idx1 = 0; idx1 < a; idx1++) {
    				  int q = forLetIdxList.get(idx1);

    				  if (p < q) {
    					  isXPathExprOk = true;

    					  break;
    				  }
    			  }

    			  if (isXPathExprOk) {
    				  break; 
    			  }
    		  }

    		  if (!isXPathExprOk) {
    			  error(XPATHErrorResources.ER_FOR_EXPR_7, new Object[]{});  
    		  }
    	  }
      }
      
      restoreTokenQueueXPathParsePos(prevTokenQueuePos);
            
      while (!tokenIs(Keywords.RETURN) && m_token != null) {
          String varBindingName = null;                    
          
          if ((forExprVarBindingList.size() > 0) && tokenIs(',') && lookahead('$', 1)) {
        	  nextToken();
        	  nextToken();              

        	  varBindingName = xpathParseLocalVariableName();

        	  nextToken();              

        	  consumeExpected("in");
          }
          else if (tokenIs('$')) {
        	  nextToken();

        	  varBindingName = xpathParseLocalVariableName();

        	  nextToken();              

        	  consumeExpected("in");
          }
          
          if (tokenIs("in")) {
        	 error(XPATHErrorResources.ER_FOR_EXPR_1, new Object[]{});  
          }
          
          List<String> strList1 = new ArrayList<String>();
          
          int retCount = 0;
          
          String varBindingXpathStr = null;
          
          if (tokenIs(Keywords.FOR)) {
        	  // There's XPath nested 'for' expression
        	  
        	  strList1.add(m_token);
              nextToken();
              
              while (m_token != null) {
            	 if (tokenIs(Keywords.RETURN)) {
            		 retCount++;
            		 
            		 if (retCount == 2) {
            			break; 
            		 }
            	 }
            	 
            	 strList1.add(m_token);
            	 nextToken();
              }
          }
          else {        	          	  
        	  StringBuffer strBuff = new StringBuffer();
        	  String str1 = null;
        	  
        	  while (m_token != null) {
        		 strBuff.append(m_token + " ");
        		 str1 = (strBuff.toString()).trim();
        		 
        		 if (lookahead(Keywords.RETURN, 1) || (lookahead(',', 1) && (StringUtil.isStrHasBalancedParentheses(str1, '(', ')') && 
        				                                                     StringUtil.isStrHasBalancedParentheses(str1, '[', ']')))) {
        			nextToken();        			
        			
        			varBindingXpathStr = str1; 
        			
        			break; 
        		 }        		 
        		 
        		 nextToken();
        	  }
          }
          
          if (varBindingXpathStr == null) {
        	  if (",".equals(strList1.get(strList1.size() - 1))) {
        		  strList1 = strList1.subList(0, strList1.size() - 1); 
        	  }

        	  varBindingXpathStr = getXPathStrFromComponentParts(strList1);
          }
          else {
        	  varBindingXpathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(varBindingXpathStr);
          }
          
          XPathForAndQuantifiedExprVarBinding forExprVarBinding = new XPathForAndQuantifiedExprVarBinding();
          forExprVarBinding.setVarName(varBindingName);
          forExprVarBinding.setXPathExprStr(varBindingXpathStr);
          
          forExprVarBindingList.add(forExprVarBinding);
          
          if (tokenIs(Keywords.RETURN)) {
             break; 
          }
      }
      
      if (",".equals(getTokenRelative(-2))) {
    	 // Previous token is ','
    	 
    	 error(XPATHErrorResources.ER_FOR_EXPR_3, new Object[]{}); 
      }
      
      if (forExprVarBindingList.size() == 0) {
    	 error(XPATHErrorResources.ER_FOR_EXPR_4, new Object[]{});
      }
      
      consumeExpected(Keywords.RETURN);
      
      int forExprStartQueueMark = (prevTokenQueuePos.getQueueMark() - 1);
      
      StringBuffer strBuff = new StringBuffer();      
      String str1 = null;            
      
      boolean isXpathSeqConstr = false;
      boolean isXpathSeqConstr2 = false;
      
      TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      if (forExprStartQueueMark == 1) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '[', ']')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '{', '}')
    				           && !str1.contains(Keywords.LET)) {    			  
    				 isXpathSeqConstr = true;

    				 consumeExpected(',');

    				 str1 = (str1.substring(0, str1.length() - 1)).trim();

    				 break;
    		  }
    		  
    		  nextToken();
    	  }
      }
      else if (m_isFunctionArgumentParse) {
    	  if (tokenIs('(')) {
    		  while (m_token != null) {
    			  strBuff.append(m_token + " ");
    			  str1 = (strBuff.toString()).trim();

    			  if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) 
    					                                   && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    				  isXpathSeqConstr2 = true;

    				  consumeExpected(')');

    				  break;
    			  }

    			  nextToken();
    		  }
    	  }
    	  else {
              while (m_token != null) {
            	  strBuff.append(m_token + " ");
    			  str1 = (strBuff.toString()).trim();    			  
    			  
    			  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')
			                       && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '[', ']')
			                       && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '{', '}')) {
    				 isXpathSeqConstr2 = true;
    				 
    				 str1 = (str1.substring(0, str1.length() - 1)).trim();
    				 
    				 break;
    			  }
    			  else if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')
    					                && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '[', ']')
    					                && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '{', '}')) {
    				  isXpathSeqConstr2 = true;

    				  str1 = (str1.substring(0, str1.length() - 1)).trim();

    				  break;
    			  }
    			  
            	  nextToken();
              }
    	  }
      }
      
      if (isXpathSeqConstr) {
    	  strBuff = new StringBuffer();
    	  
    	  while (m_token != null) {
    		 strBuff.append(m_token + " ");    		 
    		 
    		 nextToken();
    	  }
    	  
    	  String str2 = (strBuff.toString()).trim();
    	      	  
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    	  
    	  xpathForExpr.setForExprVarBindingList(forExprVarBindingList);
    	  xpathForExpr.setReturnExprXPathStr(str1);
    	  xpathForExpr.setXPathExprSuffixStr(str2);
      }
      else if (isXpathSeqConstr2) {
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  
    	  xpathForExpr.setForExprVarBindingList(forExprVarBindingList);
    	  xpathForExpr.setReturnExprXPathStr(str1);    	  
      }
      else {    	  
    	  List<String> xPathReturnExprStrPartsList = new ArrayList<String>();

    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos2);

    	  while (m_token != null) {
    		  if (tokenIs(')')) {            
    			  if (lookahead(null, 1) && "(".equals(prevTokenStr)) {
    				  break;    
    			  }
    			  else {
    				  xPathReturnExprStrPartsList.add(m_token);
    				  nextToken();
    			  }
    		  }
    		  else if (tokenIs(',') && (",".equals(prevTokenStr) || "(".equals(prevTokenStr))) {
    			  String lstStrJoin = xPathReturnExprStrPartsList.toString();
    			  lstStrJoin = lstStrJoin.substring(1, lstStrJoin.length()-1);

    			  if (StringUtil.isStrHasBalancedParentheses(lstStrJoin, '(', ')')) {        	
    				  break;
    			  }
    			  else {
    				  xPathReturnExprStrPartsList.add(m_token);
    				  nextToken();
    			  }
    		  }
    		  else {
    			  xPathReturnExprStrPartsList.add(m_token);
    			  nextToken();
    		  }
    	  }

    	  String xPathReturnExprStr = getXPathStrFromComponentParts(xPathReturnExprStrPartsList);
    	  
    	  if (!(xPathReturnExprStr.startsWith(Keywords.FOR) || xPathReturnExprStr.startsWith(Keywords.LET)
    			                                            || xPathReturnExprStr.startsWith(Keywords.SOME)
    			                                            || xPathReturnExprStr.startsWith(Keywords.EVERY)
    			                                            || xPathReturnExprStr.startsWith(Keywords.IF)
    			                                            || xPathReturnExprStr.startsWith("$"))) {
    		  if (xPathReturnExprStr.contains(Keywords.RETURN)) {
    			  error(XPATHErrorResources.ER_FOR_EXPR_5, new Object[]{}); 
    		  }
    	  }

    	  xpathForExpr.setForExprVarBindingList(forExprVarBindingList);
    	  xpathForExpr.setReturnExprXPathStr(xPathReturnExprStr);    	      	  
      }
      
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
      
      return xpathForExpr;
  }
  
  protected XPathLetExpr xpathParseLetExpr(String prevTokenStr) throws javax.xml.transform.TransformerException
  {
      int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
      
      nextToken();
      
      insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_LET_EXPR);
      
      XPathLetExpr xpathLetExpr = new XPathLetExpr();
      
      List<XPathLetExprVarBinding> letExprVarBindingList = new ArrayList<XPathLetExprVarBinding>();
      
      TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      StringBuffer strBuff = new StringBuffer();
	  String str1 = null;
      
      while (m_token != null) {
          String varBindingName = null;
          
          if ((letExprVarBindingList.size() > 0) && tokenIs(',') && lookahead('$', 1)) {          
        	  nextToken();
        	  nextToken();              

        	  varBindingName = xpathParseLocalVariableName();

        	  nextToken();              

        	  consumeExpected(':');
        	  consumeExpected('=');                      	  
          }
          else if (tokenIs('$')) {
              nextToken();
              
              varBindingName = xpathParseLocalVariableName();             
              
              nextToken();
              
              consumeExpected(':');              
              consumeExpected('=');
          }
          
          String varBindingXPathStr = null;
          
          boolean isXPathExprOk = false;
                           
          if (tokenIs('(')) {
        	  strBuff = new StringBuffer();
        	  
        	  while (m_token != null) {
        		  strBuff.append(m_token + " ");
        		  str1 = (strBuff.toString()).trim();

        		  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
        			  consumeExpected(')');
        			  
        			  if (!tokenIs('[')) {        				  
        				  while (m_token != null) {
        					  strBuff.append(m_token + " ");
        					  str1 = (strBuff.toString()).trim();

        					  if (tokenIs(Keywords.RETURN)) {
        						  str1 = str1.substring(0, str1.length() - 6);
        						  str1 = str1.trim();

        						  isXPathExprOk = true;

        						  varBindingXPathStr = str1;

        						  break; 
        					  }
        					  else if (tokenIs(',')) { 
        						  str1 = str1.substring(0, str1.length() - 1);
        						  str1 = str1.trim();

        						  isXPathExprOk = true;

        						  varBindingXPathStr = str1;

        						  break;
        					  }

        					  nextToken();
        				  }
        			  }
        			  else {        				         				  
        				 while (m_token != null) {
        					strBuff.append(m_token + " ");
        	        		str1 = (strBuff.toString()).trim();
        	        		
        	        		if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')) {        	        			
        	        		   consumeExpected(']');
        	        		   
        	        		   if (!(tokenIs(',') || tokenIs(Keywords.RETURN))) {        	        			  
        	        			  while (m_token != null) {
        	        				 strBuff.append(m_token + " ");
        	        	        	 str1 = (strBuff.toString()).trim();
        	        	        	         	        	        	 
        	        	        	 if (tokenIs(Keywords.RETURN)) {
        	        	        		str1 = str1.substring(0, str1.length() - 6);
         	        	        	    str1 = str1.trim();
         	        	        	    
         	        	        	    isXPathExprOk = true;

         	          				    varBindingXPathStr = str1;
         	          				  
         	          				    break; 
        	        	        	 }
        	        	        	 else if (tokenIs(',')) { 
         	        	        	    str1 = str1.substring(0, str1.length() - 1);
         	        	        	    str1 = str1.trim();
         	        	        	    
         	        	        	    isXPathExprOk = true;

         	          				    varBindingXPathStr = str1;
         	          				  
         	          				    break;
         	        	        	 }
        	        	        		
        	        				 nextToken();
        	        			  }
        	        		   }
        	        		   else {
        	        			   isXPathExprOk = true;
        	        			   
        	        			   varBindingXPathStr = str1; 
        	        			   
        	        			   break;
        	        		   }
        	        		   
        	        		   break;
        	        		}
        	        		
        	        		if (isXPathExprOk) {
        	        			break;  
        	        		}
        	        		
        	        		nextToken();
        				 }
        			  }        			  
        		  }        		  
        		          		  
        		  if (isXPathExprOk) {
        			 break;  
        		  }
        		  
        		  nextToken();
        	  }
          }
          else if (tokenIs(Keywords.FUNCTION)) {
        	  strBuff = new StringBuffer();
        	          	          	          	  
        	  while (m_token != null) {
        		  strBuff.append(m_token + " ");
        		  str1 = (strBuff.toString()).trim();

        		  if (tokenIs('}') && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) {
        			  isXPathExprOk = true;
        			  
        			  str1 = str1.replace(": =", ":=");
        	    	  
        			  int idx = str1.indexOf(" : ");
        	    		
        			  if (idx != -1) {
        				  // The substring " : " is within string literal

        				  String prefixStr = str1.substring(0, idx);
        				  String suffixStr = str1.substring(idx + 3);

        				  if (!(prefixStr.contains("'") && suffixStr.contains("'"))) {
        					 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 
        				  }
        			  }

        			  varBindingXPathStr = str1;        			         	    		
        			  
        			  consumeExpected('}');

        			  break;
        		  }

        		  nextToken();
        	  }
          }
          
          if (isXPathExprOk) {        		 
        	  XPathLetExprVarBinding letExprVarBinding = new XPathLetExprVarBinding();
        	  
        	  varBindingXPathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(varBindingXPathStr);
        	  
        	  if (varBindingXPathStr.startsWith("(") && varBindingXPathStr.endsWith(")")) {
        		 varBindingXPathStr = (varBindingXPathStr.substring(1, varBindingXPathStr.length() - 1)).trim();  
        	  }
              
        	  letExprVarBinding.setVarName(varBindingName);
              letExprVarBinding.setXPathExprStr(varBindingXPathStr);

              letExprVarBindingList.add(letExprVarBinding);
     	  } 
          else {        	          	  
        	  strBuff = new StringBuffer();
        	  
        	  String probableErrTokenStr = getTokenRelative(0);
        	  
        	  if ((Keywords.LET).equals(probableErrTokenStr)) {
        		 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ probableErrTokenStr });  
        	  }
        	  
        	  while (m_token != null) {
        		 strBuff.append(m_token + " ");
        		 str1 = (strBuff.toString()).trim();
        		 
        		 if (lookahead(Keywords.RETURN, 1) && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')
		                                           && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')
		                                           && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) {
                     isXPathExprOk = true;
                     
                     nextToken();
        			 
        			 break; 
        		 }
        		 else if (lookahead(',', 1) && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')
        				                    && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')
        				                    && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) {
        			 isXPathExprOk = true;
        			 
        			 nextToken();
        			 
        			 break;
        		 }
        		 
        		 nextToken();
        	  }
        	  
        	  if (isXPathExprOk) {
        		 varBindingXPathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
        		 
        		 XPathLetExprVarBinding letExprVarBinding = new XPathLetExprVarBinding();
                 letExprVarBinding.setVarName(varBindingName);
                 letExprVarBinding.setXPathExprStr(varBindingXPathStr);

                 letExprVarBindingList.add(letExprVarBinding);
        	  }        	  
          }          

          if (tokenIs(Keywords.RETURN)) {
              break; 
          }          
      }
      
      consumeExpected(Keywords.RETURN);
      
      int letExprStartQueueMark = (prevTokenQueuePos.getQueueMark() - 1);
      
      strBuff = new StringBuffer();                  
      
      boolean isXpathSeqConstr = false;
      boolean isXpathSeqConstr2 = false;
      
      TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      if (letExprStartQueueMark == 1) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '[', ']')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '{', '}')
    				           && !str1.contains(Keywords.LET)) {    			  
    				 isXpathSeqConstr = true;

    				 consumeExpected(',');

    				 str1 = (str1.substring(0, str1.length() - 1)).trim();

    				 break;
    		  }
    		  
    		  nextToken();
    	  }
      }
      else if (m_isFunctionArgumentParse && tokenIs('(')) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) 
    				                                                     && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    			  isXpathSeqConstr2 = true;

    			  consumeExpected(')');

    			  break;
    		  }
    		  
    		  nextToken();
    	  }
      }
      
      if (isXpathSeqConstr) {
    	  strBuff = new StringBuffer();
    	  
    	  while (m_token != null) {
    		 strBuff.append(m_token + " ");    		 
    		 
    		 nextToken();
    	  }
    	  
    	  String str2 = (strBuff.toString()).trim();
    	      	  
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    	  
    	  xpathLetExpr.setLetExprVarBindingList(letExprVarBindingList);
    	  xpathLetExpr.setReturnExprXPathStr(str1);
    	  xpathLetExpr.setXPathExprSuffixStr(str2);
      }
      else if (isXpathSeqConstr2) {
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  
    	  xpathLetExpr.setLetExprVarBindingList(letExprVarBindingList);
    	  xpathLetExpr.setReturnExprXPathStr(str1); 
      }
      else {    	  
    	  List<String> xPathReturnExprStrPartsList = new ArrayList<String>();

    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos2);

    	  while (m_token != null) {
    		  if (tokenIs(')')) {            
    			  if (lookahead(null, 1) && "(".equals(prevTokenStr)) {
    				  break;    
    			  }
    			  else {
    				  xPathReturnExprStrPartsList.add(m_token);
    				  nextToken();
    			  }
    		  }
    		  else if (tokenIs(',') && (",".equals(prevTokenStr) || "(".equals(prevTokenStr))) {
    			  String lstStrJoin = xPathReturnExprStrPartsList.toString();
    			  lstStrJoin = lstStrJoin.substring(1, lstStrJoin.length()-1);

    			  if (StringUtil.isStrHasBalancedParentheses(lstStrJoin, '(', ')')) {        	
    				  break;
    			  }
    			  else {
    				  xPathReturnExprStrPartsList.add(m_token);
    				  nextToken();
    			  }
    		  }
    		  else {
    			  xPathReturnExprStrPartsList.add(m_token);
    			  nextToken();
    		  }
    	  }

    	  String xPathReturnExprStr = getXPathStrFromComponentParts(xPathReturnExprStrPartsList);
    	  
    	  if (!(xPathReturnExprStr.startsWith(Keywords.FOR) || xPathReturnExprStr.startsWith(Keywords.LET)
    			                                            || xPathReturnExprStr.startsWith(Keywords.SOME)
    			                                            || xPathReturnExprStr.startsWith(Keywords.EVERY)
    			                                            || xPathReturnExprStr.startsWith(Keywords.IF)
    			                                            || xPathReturnExprStr.startsWith("$"))) {
    		  if (xPathReturnExprStr.contains(Keywords.RETURN) && !XPath3RegexUtil.isFuncCallString(xPathReturnExprStr)) {
    			 error(XPATHErrorResources.ER_FOR_EXPR_5, new Object[]{}); 
    		  }
    	  }

    	  xpathLetExpr.setLetExprVarBindingList(letExprVarBindingList);
    	  xpathLetExpr.setReturnExprXPathStr(xPathReturnExprStr);    	      	  
      }
      
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
      
      return xpathLetExpr;
  }
  
  protected XPathQuantifiedExpr xpathParseQuantifiedExpr(String prevTokenStrBeforeQuantifier, int quantifierExprType) 
                                                                                                                    throws javax.xml.transform.TransformerException
  {
      int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
      
      nextToken();
      
      insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_QUANTIFIED_EXPR);
      
      XPathQuantifiedExpr xpathQuantifiedExpr = new XPathQuantifiedExpr();
      xpathQuantifiedExpr.setCurrentXPathQuantifier(quantifierExprType);
      
      List<XPathForAndQuantifiedExprVarBinding> quantifiedExprVarBindingList = new 
                                                           ArrayList<XPathForAndQuantifiedExprVarBinding>();
      
      TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      while (!tokenIs(Keywords.SATISFIES) && m_token != null)
      {
          String varBindingName = null;
          
          if ((quantifiedExprVarBindingList.size() > 0) && tokenIs(',') && lookahead('$', 1)) {
        	  nextToken();
        	  nextToken();              

        	  varBindingName = xpathParseLocalVariableName();

        	  nextToken();              

        	  consumeExpected("in");
          }
          else if (tokenIs('$')) {
        	  nextToken();

        	  varBindingName = xpathParseLocalVariableName();

        	  nextToken();              

        	  consumeExpected("in");
          }
          
          List<String> bindingXPathExprStrPartsList = new ArrayList<String>();
          
          while (!((tokenIs('$') && lookahead("in", 2)) || tokenIs(Keywords.SATISFIES)) && 
                                                                          m_token != null) {
             bindingXPathExprStrPartsList.add(m_token);
             nextToken();
          }
          
          if (",".equals(bindingXPathExprStrPartsList.get(bindingXPathExprStrPartsList.
                                                                                   size() - 1))) {
             bindingXPathExprStrPartsList = bindingXPathExprStrPartsList.subList(0, 
                                                                   bindingXPathExprStrPartsList.size() - 1); 
          }
          
          String varBindingXpathStr = getXPathStrFromComponentParts(
                                                                bindingXPathExprStrPartsList);
          
          XPathForAndQuantifiedExprVarBinding quantifiedExprVarBinding = new XPathForAndQuantifiedExprVarBinding();
          quantifiedExprVarBinding.setVarName(varBindingName);
          quantifiedExprVarBinding.setXPathExprStr(varBindingXpathStr);
          
          quantifiedExprVarBindingList.add(quantifiedExprVarBinding);
          
          if (tokenIs(Keywords.SATISFIES)) {
             break; 
          }
      }      
      
      consumeExpected(Keywords.SATISFIES);
      
      int quantifiedExprStartQueueMark = (prevTokenQueuePos.getQueueMark() - 1);
      
      StringBuffer strBuff = new StringBuffer();      
      String str1 = null;            
      
      boolean isXpathSeqConstr = false;
      boolean isXpathSeqConstr2 = false;
      
      TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      if (quantifiedExprStartQueueMark == 1) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '[', ']')
    				           && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '{', '}')
    				           && !str1.contains(Keywords.LET)) {    			  
    				 isXpathSeqConstr = true;

    				 consumeExpected(',');

    				 str1 = (str1.substring(0, str1.length() - 1)).trim();

    				 break;
    		  }
    		  
    		  nextToken();
    	  }
      }
      else if (m_isFunctionArgumentParse && tokenIs('(')) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) 
    				                                                     && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    			  isXpathSeqConstr2 = true;

    			  consumeExpected(')');

    			  break;
    		  }
    		  
    		  nextToken();
    	  }
      }
      else if (tokenIs('(')) {
    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();
    		  
    		  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    			  isXpathSeqConstr2 = true;

    			  consumeExpected(')');
    			  
    			  str1 = (str1.substring(1, str1.length() - 1)).trim();

    			  break; 
    		  }
    		  
    		  nextToken();
    	  }
      }
      
      if (isXpathSeqConstr) {
    	  strBuff = new StringBuffer();
    	  
    	  while (m_token != null) {
    		 strBuff.append(m_token + " ");    		 
    		 
    		 nextToken();
    	  }
    	  
    	  String str2 = (strBuff.toString()).trim();
    	      	  
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    	  
    	  xpathQuantifiedExpr.setQuantifiedExprVarBindingList(quantifiedExprVarBindingList);
    	  xpathQuantifiedExpr.setXPathQuantifierTestStr(str1);
    	  xpathQuantifiedExpr.setXPathExprSuffixStr(str2);
      }
      else if (isXpathSeqConstr2) {
    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	  
    	  xpathQuantifiedExpr.setQuantifiedExprVarBindingList(quantifiedExprVarBindingList);
    	  xpathQuantifiedExpr.setXPathQuantifierTestStr(str1); 
      }
      else {    	  
    	  List<String> xPathTestExprStrPartsList = new ArrayList<String>();
    	  
    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos2);
          
          while (m_token != null) {
             if (tokenIs(')')) {            
                if (lookahead(null, 1) && "(".equals(prevTokenStrBeforeQuantifier)) {
                   break;    
                }
                else {
                   xPathTestExprStrPartsList.add(m_token);
                   nextToken();
                }
             }
             else if (m_isXPathPredicateParsingActive && tokenIs(']')) {
                break;    
             }
             else {
                xPathTestExprStrPartsList.add(m_token);
                nextToken();
             }
          }
          
          String xPathTestExprStr = getXPathStrFromComponentParts(xPathTestExprStrPartsList);
          
          xpathQuantifiedExpr.setQuantifiedExprVarBindingList(quantifiedExprVarBindingList);
          xpathQuantifiedExpr.setXPathQuantifierTestStr(xPathTestExprStr);    	      	  
      }
      
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
      
      return xpathQuantifiedExpr;
  }
  
  protected XPathIfExpr xpathParseIfExpr() throws javax.xml.transform.TransformerException
  {
      int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
      
      XPathIfExpr xpathIfExpr = new XPathIfExpr();
      
      TokenQueuePosition prevTokenQueuePos1 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
      
      StringBuffer strBuff = new StringBuffer();
      
      String branchConditionXpathStr = null;
      String thenClauseXpathStr = null;
      String elseClauseXpathStr = null;
      
      consumeExpected(Keywords.IF);
      
      boolean isXPathExprOk = false;
      
      while (m_token != null) {
    	 strBuff.append(m_token + " ");
    	 branchConditionXpathStr = (strBuff.toString()).trim();
    	 
    	 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(branchConditionXpathStr, '(', ')')) {
    		isXPathExprOk = true;
    		
    		branchConditionXpathStr = (branchConditionXpathStr.substring(1, branchConditionXpathStr.length() - 1)).trim();
    		
    		consumeExpected(')');
    		
    		break;
    	 }
    	 
    	 nextToken();
      }
      
      if (isXPathExprOk) {
    	  isXPathExprOk = false;
    	  
    	  strBuff = new StringBuffer(); 
    	  
    	  consumeExpected(Keywords.THEN);
    	  
    	  while (m_token != null) {
    	     strBuff.append(m_token + " ");
    	     thenClauseXpathStr = (strBuff.toString()).trim();
    	     
    	     if (lookahead(Keywords.ELSE, 1) && StringUtil.isStrHasBalancedParentheses(thenClauseXpathStr, '(', ')')) {
    	    	isXPathExprOk = true;
    	    	
    	    	if (!"()".equals(thenClauseXpathStr.replaceAll("\\s*", ""))) {    	    	
    	    		if (thenClauseXpathStr.startsWith("(") && thenClauseXpathStr.endsWith(")")) {
    	    			thenClauseXpathStr = (thenClauseXpathStr.substring(1, thenClauseXpathStr.length() - 1)).trim();
    	    		}
    	    	}
    	    	
    	    	nextToken();
    	    	
    	    	break;
    	     }
    	     
    	     nextToken();
    	  }
    	  
    	  if (isXPathExprOk) {
    		 isXPathExprOk = false;
    		 
    		 strBuff = new StringBuffer();
    		  
    		 consumeExpected(Keywords.ELSE);
    		 
    		 boolean isIfExprPrefix = false;
    		 
    		 while (m_token != null) {
    			 strBuff.append(m_token + " ");
    			 elseClauseXpathStr = (strBuff.toString()).trim();
    			     			     			 
    			 if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1), '(', ')')
    					          && StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1), '[', ']')) {
     				isIfExprPrefix = true;
     				
     				elseClauseXpathStr = elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1);
      				elseClauseXpathStr = elseClauseXpathStr.trim();
      				
      				break; 
     			 }
    			 else if (m_isFunctionArgumentParse && tokenIs(')') && StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1), '(', ')')) {
      				isIfExprPrefix = true;     				     				
      				
      				elseClauseXpathStr = elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1);
       				elseClauseXpathStr = elseClauseXpathStr.trim();
       				
       				break; 
      			 }
    			 else if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1), '(', ')')
    					               && StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1), '[', ']')) {
    				isIfExprPrefix = true;
    				
    				elseClauseXpathStr = elseClauseXpathStr.substring(0, elseClauseXpathStr.length() - 1);
    				elseClauseXpathStr = elseClauseXpathStr.trim();
    				
    				break;
    			 }
    			 
    			 nextToken();
    		 }
    		 
    		 if (!"()".equals(elseClauseXpathStr.replaceAll("\\s*", ""))) { 
    			 if (isIfExprPrefix && elseClauseXpathStr.startsWith("(") && elseClauseXpathStr.endsWith(")")) {
    				 elseClauseXpathStr = (elseClauseXpathStr.substring(1, elseClauseXpathStr.length() - 1)).trim(); 
    			 }
    		 }
    		 
    		 if ((isIfExprPrefix || !isXPathExprOk) && (StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr, '(', ')') && 
    				                                                                                           StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr, '[', ']') &&
    				                                                                                           StringUtil.isStrHasBalancedParentheses(elseClauseXpathStr, '{', '}'))) {
    			  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IF_EXPR);
    			  
    			  branchConditionXpathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(branchConditionXpathStr);
    			  thenClauseXpathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(thenClauseXpathStr);
    			  elseClauseXpathStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(elseClauseXpathStr);
    		      
    		      xpathIfExpr.setIfBranchConditionXPathStr(branchConditionXpathStr);
    		      xpathIfExpr.setThenExprXPathStr(thenClauseXpathStr);
    		      xpathIfExpr.setElseExprXPathStr(elseClauseXpathStr);
    		      
    		      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    		                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    		      
    		      return xpathIfExpr; 
    		 }
    		 else {
    			  restoreTokenQueueXPathParsePos(prevTokenQueuePos1); 
    		 }
    	  }
    	  else {
    		 restoreTokenQueueXPathParsePos(prevTokenQueuePos1); 
    	  }
      }
      else {
    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos1); 
      }
      
      boolean ifExprWithinPredicate = false;
      boolean isExtraCheck = false;
      boolean isExtraCheck2 = false;
      
      while (m_token != null) {
    	 if (tokenIs(Keywords.AND) || tokenIs(Keywords.OR)) {
    		strBuff.append(" " + m_token + " "); 
    	 }
    	 else if (m_isFunctionArgumentParse && !m_isXPathPredicateParsingActive && tokenIs(Keywords.ELSE)) {
    		TokenQueuePosition prevTokenQueuePos2 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    		
    		strBuff.append(m_token + " ");    		    		    		
    		nextToken();    		    		
    		
    		StringBuffer strBuff1 = new StringBuffer();
    		
    		while (m_token != null) {    		   
    		   strBuff1.append(m_token + " ");
    		   String str1 = (strBuff1.toString()).trim();    		       		   
    		   
    		   if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    			  strBuff.append(str1);
    			  str1 = strBuff.toString(); 
    			  nextToken();    			  
    			  
    			  if (tokenIs(')')) {
    				 String[] strArr1 = str1.split("\\[.*\\]"); 
    				 String[] strArr2 = str1.split("cast | castable | treat | instance");
    				 
    				 if ((strArr1.length == 2) && (strArr2.length == 2)) {
    					isExtraCheck2 = true;
    					 
    					break;
    				 }    				  
    				 else {
    					 restoreTokenQueueXPathParsePos(prevTokenQueuePos2);
    					 
    					 isExtraCheck = true;
    					 
    					 break;
    				 }
    			  } 
    		   }
    		   else if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')) {
    			  str1 = str1.substring(0, str1.length() - 1);    			  
    			  strBuff.append(str1);
     			  str1 = strBuff.toString();
     			  
     			  isExtraCheck2 = true;
     			  
     			  break;
    		   }
    		   
    		   nextToken();    		   
    		}    		    		
    		
    		if (isExtraCheck) {
    		   strBuff.append(m_token + " ");	
    		}
    		
    		if (isExtraCheck2) {
     		   break;	
     		}
    	 }
    	 else {
    	    strBuff.append(m_token + " ");
    	 }
    	 
    	 nextToken();
    	 
    	 if (m_isXPathPredicateParsingActive && tokenIs(']')) {
    		ifExprWithinPredicate = true;
    		
    		break; 
    	 }
      }
      
      String str1 = (strBuff.toString()).trim();
      
      str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
      
      if (isExtraCheck2) {
    	 int idx1 = str1.indexOf(Keywords.THEN);
    	 int idx2 = str1.indexOf(Keywords.ELSE);    	 
    	 
    	 if ((idx1 != -1) && (idx1 < idx2)) {
    		branchConditionXpathStr = (str1.substring(2, idx1)).trim();
    		thenClauseXpathStr = (str1.substring(idx1 + 4, idx2)).trim();
    		elseClauseXpathStr = (str1.substring(idx2 + 4)).trim();
    		
    		if (branchConditionXpathStr.startsWith("(") && branchConditionXpathStr.endsWith(")")) {
    		   branchConditionXpathStr = branchConditionXpathStr.substring(1, branchConditionXpathStr.length() - 1);
    		}
    		else {
    		   error(XPATHErrorResources.ER_IF_EXPR, new Object[] {});
    		}
    		
    		insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IF_EXPR);

    		xpathIfExpr.setIfBranchConditionXPathStr(branchConditionXpathStr);
    	    xpathIfExpr.setThenExprXPathStr(thenClauseXpathStr);
    	    xpathIfExpr.setElseExprXPathStr(elseClauseXpathStr);

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		return xpathIfExpr;  
    	 }
    	 else {
    		error(XPATHErrorResources.ER_IF_EXPR_WELL_FORMED, new Object[] {});
    	 }
      }      
      
      String[] strArr = str1.split(",(\\s*)if");
      
      if (strArr.length > 1) {
         // XPath parse for, sequence of two or more 'if' expressions    	  
    	 
    	 for (int idx = 1; idx < strArr.length; idx++) {
    		strArr[idx] = Keywords.IF + strArr[idx]; 
    	 }
    	 
    	 List<String> strList = Arrays.asList(strArr);
    	 
    	 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
    	 
         m_xpathSequenceConstructor = new XPathSequenceConstructor();
         m_xpathSequenceConstructor.setSequenceConstructorXPathParts(strList);
         
         return null;
      }
      else if ((strArr.length == 1) && ifExprWithinPredicate) {
    	 int idxBranchCondStart = str1.indexOf('(');    	  
    	 int idxThen = str1.indexOf(Keywords.THEN); 
    	 
    	 if ((idxBranchCondStart != -1) && (idxBranchCondStart < idxThen)) {
    		branchConditionXpathStr = str1.substring(idxBranchCondStart, idxThen);
    	 }
    	 
    	 int idxElse = str1.indexOf(Keywords.ELSE);    	 
    	 
    	 if ((branchConditionXpathStr != null) && (idxElse != -1)) {
    		 thenClauseXpathStr = str1.substring(idxThen + 4, idxElse);    		
    		 elseClauseXpathStr = str1.substring(idxElse + 4);

    		 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IF_EXPR);

    		 xpathIfExpr.setIfBranchConditionXPathStr(branchConditionXpathStr.trim());
    		 xpathIfExpr.setThenExprXPathStr(thenClauseXpathStr.trim());
    		 xpathIfExpr.setElseExprXPathStr(elseClauseXpathStr.trim());

    		 m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                     m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		 return xpathIfExpr;
    	 } 
    	 else {
    		 restoreTokenQueueXPathParsePos(prevTokenQueuePos1);
    	 }
      }
      else {    	     	      	 
    	 restoreTokenQueueXPathParsePos(prevTokenQueuePos1);
      }                  
            
      if (!lookahead('(', 1)) {
    	 error(XPATHErrorResources.ER_IF_EXPR, new Object[] {}); 
      }
      
      int tokenQueueSize = (m_ops.m_tokenQueue).size();
      
      int thenTokenEffectiveComputedIdx = -1;
      
      for (int idx = 0; idx < tokenQueueSize; idx++) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();
    	  
    	  if ((Keywords.THEN).equals(tokenStrValue)) {
    		 thenTokenEffectiveComputedIdx = idx;
    		 
    		 break;
    	  }
      }
      
      if (thenTokenEffectiveComputedIdx == -1) {
    	 throw new javax.xml.transform.TransformerException("XPST0003 : An XPath 'if' expression doesn't contain "
    	 		                                                                                     + "expected token 'then'.", m_sourceLocator); 
      }
      
      StringBuffer probableBranchConditionXPathStrBuff = new StringBuffer();
      
      for (int idx = 1; idx < thenTokenEffectiveComputedIdx; idx++) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();
    	  probableBranchConditionXPathStrBuff.append(tokenStrValue);
      }
      
      String probableBranchConditionExprStr = probableBranchConditionXPathStrBuff.toString();
      int thenTokenComputedRevisedIdx = 0;
      
      while (!StringUtil.isStrHasBalancedParentheses(probableBranchConditionExprStr, '(', ')')) {
    	  boolean isBreak = false;
    	  
    	  for (int idx = (thenTokenEffectiveComputedIdx + 1); idx < tokenQueueSize; idx++) {
    		 Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
        	 String tokenStrValue = tokenObj.toString();
        	 
        	 if (!(Keywords.THEN).equals(tokenStrValue)) {
        	    probableBranchConditionExprStr += tokenStrValue;  
        	 }
        	 else if (StringUtil.isStrHasBalancedParentheses(probableBranchConditionExprStr, '(', ')')) {
        		thenTokenComputedRevisedIdx = idx;
        		isBreak = true;
        		
        		break; 
        	 }
    	  }
    	  
    	  if (isBreak) {
    	     break;	  
    	  }
      }
      
      thenTokenEffectiveComputedIdx = (thenTokenComputedRevisedIdx != 0) ? 
    		                                                    thenTokenComputedRevisedIdx : thenTokenEffectiveComputedIdx;
      
      int elseTokenEffectiveComputedIdx = -1;
      
      for (int idx = (tokenQueueSize - 1); idx >= 0; idx--) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();
    	  
    	  if ((Keywords.ELSE).equals(tokenStrValue)) {
    		 elseTokenEffectiveComputedIdx = idx;
    		 
    		 break;
    	  }
      }
      
      if (elseTokenEffectiveComputedIdx == -1) {
    	  throw new javax.xml.transform.TransformerException("XPST0003 : An XPath 'if' expression doesn't contain "
                                                                                                      + "expected token 'else'.", m_sourceLocator); 
      }
      
      StringBuffer probableElseExprStrBuff = new StringBuffer();
      
      for (int idx = (elseTokenEffectiveComputedIdx + 1); idx < tokenQueueSize; idx++) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();
    	  probableElseExprStrBuff.append(tokenStrValue);
      }
      
      String probableElseExprStr = probableElseExprStrBuff.toString();
      String probableFuncArgumentSffx = null;
      
      if (!StringUtil.isStrHasBalancedParentheses(probableElseExprStr, '(', ')')) {    	  
    	 if (probableElseExprStr.contains(")(")) {
    		int idx = probableElseExprStr.indexOf(')');
    		String str2 = probableElseExprStr.substring(0, idx);
    		probableFuncArgumentSffx = probableElseExprStr.substring(idx + 1);
    		probableElseExprStr = str2; 
    	 }
      }
      
      if (probableFuncArgumentSffx == null) {
    	  int elseTokenComputedRevisedIdx = 0;
    	  
    	  while (!StringUtil.isStrHasBalancedParentheses(probableElseExprStr, '(', ')')) {
    		  boolean isBreak = false;
    		  
    		  for (int idx = (elseTokenEffectiveComputedIdx - 1); idx >= 0; idx--) {
    			  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    			  String tokenStrValue = tokenObj.toString();
    			  
    			  if ((Keywords.ELSE).equals(tokenStrValue)) {
    				  probableElseExprStr = "";
    				  
    				  for (int idx1 = (idx + 1); idx1 < tokenQueueSize; idx1++) {
    					  tokenObj = (m_ops.m_tokenQueue).elementAt(idx1);
    					  probableElseExprStr += (tokenObj.toString() + " "); 
    				  }
    				  
    				  probableElseExprStr = probableElseExprStr.trim();
    				  
    				  if (StringUtil.isStrHasBalancedParentheses(probableElseExprStr, '(', ')')) {
    					  elseTokenComputedRevisedIdx = idx; 
    					  isBreak = true;
    					  
    					  break; 
    				  }
    			  }
    		  }

    		  if (isBreak) {
    			  break; 
    		  }
    	  }

    	  elseTokenEffectiveComputedIdx = ((elseTokenComputedRevisedIdx != 0) ? elseTokenComputedRevisedIdx : elseTokenEffectiveComputedIdx);
      }
      
      List<String> branchConditionXPathStrPartList = new ArrayList<String>();
      
      int startIdx = (m_isXPathPredicateParsingActive ? 4 : 2);      
      
      for (int idx = startIdx; idx < thenTokenEffectiveComputedIdx; idx++) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();    	  
    	  
    	  if ((Keywords.CAST).equals(tokenStrValue) || (Keywords.CASTABLE).equals(tokenStrValue) 
						    			            || (Keywords.INSTANCE).equals(tokenStrValue)
						    			            || (Keywords.TREAT).equals(tokenStrValue)) {
    		  branchConditionXPathStrPartList.add(" "); 
    		  branchConditionXPathStrPartList.add(tokenStrValue);
    		  branchConditionXPathStrPartList.add(" ");
    	  }
    	  else {
    		  branchConditionXPathStrPartList.add(tokenStrValue);
    	  }
      }
      
      String thenPrevTokenStr = ((m_ops.m_tokenQueue).elementAt(
    		                                                   thenTokenEffectiveComputedIdx - 1)).toString();      
      if (!")".equals(thenPrevTokenStr)) {
    	  error(XPATHErrorResources.ER_IF_EXPR, new Object[] {}); 
      }
      
      m_queueMark = thenTokenEffectiveComputedIdx;
      m_token = Keywords.THEN;
      m_tokenChar = 't';
      
      consumeExpected(Keywords.THEN);
      
      branchConditionXPathStrPartList = branchConditionXPathStrPartList.subList(0, branchConditionXPathStrPartList.size() - 1);
      
      String[] strArr1 = str1.split("if | then");
      
      if (strArr1.length == 3) {
    	  String str2 = (strArr1[1]).trim();
    	  
    	  if (str2.startsWith("(") && str2.endsWith(")")) {
    		 branchConditionXpathStr = str2.substring(1, str2.length() - 1);
    	  }
      }
      
      if (branchConditionXpathStr == null) {
    	  branchConditionXpathStr = getXPathStrFromComponentParts(branchConditionXPathStrPartList);
      }
      
      List<String> thenExprXPathStrPartsList = new ArrayList<String>();
      
      for (int idx = (thenTokenEffectiveComputedIdx + 1); idx < elseTokenEffectiveComputedIdx; idx++) {
    	  Object tokenObj = (m_ops.m_tokenQueue).elementAt(idx);
    	  String tokenStrValue = tokenObj.toString();
    	  
    	  if ((Keywords.CAST).equals(tokenStrValue) || (Keywords.CASTABLE).equals(tokenStrValue) 
    			                                                           || (Keywords.INSTANCE).equals(tokenStrValue)
    			                                                           || (Keywords.TREAT).equals(tokenStrValue)) {
    		  thenExprXPathStrPartsList.add(" "); 
    		  thenExprXPathStrPartsList.add(tokenStrValue);
    		  thenExprXPathStrPartsList.add(" ");
    	  }
    	  else {
    	     thenExprXPathStrPartsList.add(tokenStrValue);
    	  }
      }
      
      m_queueMark = (elseTokenEffectiveComputedIdx + 1);
      m_token = Keywords.ELSE;
      m_tokenChar = 'e';
      
      consumeExpected(Keywords.ELSE);
      
      thenClauseXpathStr = getXPathStrFromComponentParts(thenExprXPathStrPartsList);
      thenClauseXpathStr = thenClauseXpathStr.trim();
      
      if (!thenClauseXpathStr.equals("()") && thenClauseXpathStr.startsWith("(") && thenClauseXpathStr.endsWith(")")) {
    	 thenClauseXpathStr = thenClauseXpathStr.substring(1, thenClauseXpathStr.length() - 1);    	 
      }
      
      if (probableFuncArgumentSffx == null) {
    	  List<String> elseExprXPathStrPartsList = new ArrayList<String>();
    	  
    	  while (m_token != null)
    	  {
    		  if (m_isXPathPredicateParsingActive && lookahead(']', 1)) {
    			  elseExprXPathStrPartsList.add(m_token);
    			  elseExprXPathStrPartsList.subList(0, elseExprXPathStrPartsList.size() - 1);
    			  
    			  nextToken();
    			  
    			  break;
    		  }
    		  else {
    			  if ((Keywords.CAST).equals(m_token) || (Keywords.CASTABLE).equals(m_token) || 
    					                                                  (Keywords.INSTANCE).equals(m_token) || (Keywords.TREAT).equals(m_token)) {
    				  elseExprXPathStrPartsList.add(" "); 
    				  elseExprXPathStrPartsList.add(m_token);
    				  elseExprXPathStrPartsList.add(" ");
    			  }
    			  else {
    				  elseExprXPathStrPartsList.add(m_token);
    			  }

    			  nextToken();
    		  }          
    	  }

    	  elseClauseXpathStr = getXPathStrFromComponentParts(elseExprXPathStrPartsList);
    	  elseClauseXpathStr = elseClauseXpathStr.trim();
    	  
    	  if (!elseClauseXpathStr.equals("()") && elseClauseXpathStr.startsWith("(") && elseClauseXpathStr.endsWith(")")) {
    		  String probableElseXPathStr = (elseClauseXpathStr.substring(1, elseClauseXpathStr.length() - 1)).trim();
    		  
    		  if (probableElseXPathStr.startsWith(Keywords.IF)) {
    			  elseClauseXpathStr = probableElseXPathStr;	 
    		  }
    	  }
      }
      else {
    	  elseClauseXpathStr = probableElseExprStr;
    	  
    	  while (m_token != null) {
    		 nextToken();  
    	  }
      }
      
      insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IF_EXPR);
      
      xpathIfExpr.setIfBranchConditionXPathStr(branchConditionXpathStr);
      xpathIfExpr.setThenExprXPathStr(thenClauseXpathStr);
      xpathIfExpr.setElseExprXPathStr(elseClauseXpathStr);
      
      xpathIfExpr.setSuffixXPathStr(probableFuncArgumentSffx);
      
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
      
      return xpathIfExpr;      
  }

  /**
   * 
   * OrExpr  ::=  AndExpr
   * | OrExpr 'or' AndExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void OrExpr() throws javax.xml.transform.TransformerException
  {

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
	  
	  String str1 = null;
	  String str2 = null;

	  if (tokenIs('(')) {
		  if (lookahead(')', 1)) {
			  consumeExpected('(');
			  
			  xpathParseEmptyLiteralSequence();
		  }
		  else if (!m_isXPathPredicateParsingActive) {
			  TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
			  
              StringBuffer strBuff = new StringBuffer();
              boolean isXPathExprOk = false;
              
              while (m_token != null) {
            	  strBuff.append(m_token + " ");
            	  str1 = (strBuff.toString()).trim();
            	  
            	  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
            		  isXPathExprOk = true;

            		  consumeExpected(')');

            		  break;
            	  }

            	  nextToken();
              }
              
              if (isXPathExprOk && tokenIs("or")) {
            	  consumeExpected("or");
            	  
            	  strBuff = new StringBuffer();
                  isXPathExprOk = false;
                  
                  while (m_token != null) {
                	  strBuff.append(m_token + " ");
                	  str2 = (strBuff.toString()).trim();
                	  
                	  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
                		  isXPathExprOk = true;

                		  consumeExpected(')');

                		  break;
                	  }

                	  nextToken();
                  }
                  
                  if (isXPathExprOk) {
                	  insertOp(opPos, 2, OpCodes.OP_OR);
                	  
                	  m_xpath_or_expr_lstr = str1;
                	  m_xpath_or_expr_rstr = str2;
                	  
                	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
                  }
                  else {
                	  restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
                  }
              }
              else {
            	  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
              }
		  }
	  }

	  if ((m_token != null) && tokenIs("or"))
	  {
		  nextToken();
		  
		  insertOp(opPos, 2, OpCodes.OP_OR);
		  
		  if (tokenIs('(') && lookahead(')', 1)) {
			  consumeExpected('(');
			  
			  xpathParseEmptyLiteralSequence();
		  }
		  else {
			  OrExpr();

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
					                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
		  }
	  }
	  else if ((m_token != null) && tokenIs(Keywords.AND))
	  {
		  nextToken();
		  
		  insertOp(opPos, 2, OpCodes.OP_AND);
		  
		  if (tokenIs('(') && lookahead(')', 1)) {    	 
			  consumeExpected('(');
			  
			  xpathParseEmptyLiteralSequence();
		  }
		  else {
			  AndExpr();

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
					                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
		  }
	  }
	  else if (m_token != null) {
		  AndExpr();

		  if ((m_token != null) && tokenIs(Keywords.OR))
		  {
			  nextToken();
			  
			  insertOp(opPos, 2, OpCodes.OP_OR);
			  
			  OrExpr();

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
					                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
		  }
	  }
  }

  /**
   * 
   * AndExpr  ::=  EqualityExpr
   * | AndExpr 'and' EqualityExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void AndExpr() throws javax.xml.transform.TransformerException
  {

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  if (tokenIs('(') && lookahead(')', 1)) {
		  consumeExpected('(');
		  
		  xpathParseEmptyLiteralSequence();
	  }
	  else {		  		  
		  EqualityExpr(-1);
	  }

	  if ((m_token != null) && tokenIs(Keywords.AND))
	  {
		  nextToken();
		  
		  insertOp(opPos, 2, OpCodes.OP_AND);
		  
		  AndExpr();

		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
				                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
	  }
  }

  /**
   *
   * @returns an Object which is either a String, a Number, a Boolean, or a vector
   * of nodes.
   *
   * EqualityExpr  ::=  RelationalExpr
   * | EqualityExpr '=' RelationalExpr
   * | EqualityExpr 'eq' RelationalExpr
   * | EqualityExpr 'ne' RelationalExpr
   *
   *
   * @param addPos Position where expression is to be added, or -1 for append.
   *
   * @return the position at the end of the equality expression.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int EqualityExpr(int addPos) throws javax.xml.transform.TransformerException
  {
      
    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    if (-1 == addPos)
      addPos = opPos;
    
    if (tokenIs('(')) {
      if (Keywords.EQUAL.equals(getTokenRelative(-2))) {
    	  // Previous token is, '='	  
    	  
    	  /**
    	   * XPath parse for rhs of general comparison operators, =, !=.
    	   * rhs of these operators that're handled here, have syntax of
    	   * type (a,b,c ...), i.e a literal sequence.
    	   */
    	  
    	  TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    	  
    	  nextToken();
    	  
    	  if (tokenIs(')') && lookahead(null, 1) && !m_isFunctionArgumentParse) {
    		 xpathParseEmptyLiteralSequence();
    		  
    		 return addPos;
    	  }
    	  else if (tokenIs(')') && lookahead(')', 1) && lookahead(null, 2) && m_isFunctionArgumentParse) {    		 
    		 xpathParseEmptyLiteralSequence();
   		  
    		 return addPos;
    	  }
    	  else if (!tokenIs(')') && !lookahead(null, 1)) {
    		  List<String> seqXPathItems = new ArrayList<String>();
    		      		  
    		  while (m_token != null) {
    			  List<String> xpathExprTokens = new ArrayList<String>();                 

    			  xpathParseSequenceConstructorItemExpr(xpathExprTokens);

    			  if (xpathExprTokens.size() > 0) {
    				  String seqItemXPath = getXPathStrFromComponentParts(xpathExprTokens);
    				  
    				  if (seqItemXPath.endsWith(")")) {
    					  seqItemXPath = seqItemXPath.substring(0, seqItemXPath.length());    
    				  }    			                   

    				  seqXPathItems.add(seqItemXPath);
    			  }    			      			  

    			  if (m_token != null) {
    				  nextToken();   
    			  }
    		  }    		      		  
    		  
    		  boolean isXPathParseOkToProceed = true;
                            
              for (int idx = 0; idx < seqXPathItems.size(); idx++) {
                 String seqItemXPathExprStr = seqXPathItems.get(idx);
                 
                 if (m_isXPathPredicateParsingActive && (idx == (seqXPathItems.size()-1))) {
                	if (seqItemXPathExprStr.endsWith(")")) {
                	   seqItemXPathExprStr = seqItemXPathExprStr.substring(0, seqItemXPathExprStr.length()-1);
                	   seqXPathItems.set(idx, seqItemXPathExprStr);                	   
   				    } 
                 }
                 
                 char lParenChar = '(';
                 char rParenChar = ')';                 
                 boolean isStrBalanceParen = StringUtil.isStrHasBalancedParentheses(seqItemXPathExprStr, lParenChar, rParenChar);
                 
                 if (!isStrBalanceParen) {
                    isXPathParseOkToProceed = false;
                    
                    break;
                 }
              }
              
              if (isXPathParseOkToProceed) {
            	  if (m_isXPathPredicateParsingActive) {            		  
            		 /**
            		  * An XPath parse above has gone one token ahead, than
            		  * what should be. We set these variables, to their expected
            		  * values.    
            		  */
            		 m_tokenChar = ']';
            		 m_token = "]";
            	  }
            	  else {
                     nextToken();
            	  }
            	  
                  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
                  
                  m_xpathSequenceConstructor = new XPathSequenceConstructor();                 
                  m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqXPathItems);                  
                  
                  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                              m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
                  
                  return addPos;
              }
              else {
            	  restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
              }
    	   }
        }
    }

    RelationalExpr(-1);

    if (m_token != null)
    {
      if (tokenIs('!'))
      {
        if (lookahead('=', 1)) 
        {
           nextToken();
           nextToken();
           
           insertOp(addPos, 2, OpCodes.OP_NOTEQUALS);

           int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;
           
           addPos = EqualityExpr(addPos);
           m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
           addPos += 2;
        }
        else 
        {
           // XPath parse for simple map operator '!'        	           
            
           nextToken();
           
           insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_SIMPLE_MAP);

           int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

           addPos = EqualityExpr(addPos);
           m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
           addPos += 2;  
        }
      }
      else if (tokenIs('='))
      {            	  
    	  nextToken();
    	  
    	  if (lookahead(Keywords.TO, 1)) {    		 
    		 StringBuffer strBuffer = new StringBuffer();
    		 
    		 String str1 = null;
    		 String str2 = null;
    		 
    		 Lexer.resetXPathOpMap(m_expression, m_ops);
    		 
    		 ObjectVector tokenQueue = m_ops.getTokenQueue();
    		 int size1 = tokenQueue.size();
    		 
    		 for (int idx = 0; idx < (m_queueMark - 2); idx++) {
    			Object obj1 = tokenQueue.elementAt(idx);
    			String str1_a = getStrValueFromTokenObj(obj1);
    			
    			strBuffer.append(str1_a + " ");
    		 }
    		 
    		 str1 = (strBuffer.toString()).trim(); 
    		 
    		 strBuffer = new StringBuffer();
    		 
             for (int idx = (m_queueMark - 1); idx < size1; idx++) {
            	 Object obj1 = tokenQueue.elementAt(idx);
            	 String str1_a = getStrValueFromTokenObj(obj1);

            	 strBuffer.append(str1_a + " "); 
    		 }
             
             str2 = (strBuffer.toString()).trim();
             
             while (m_token != null) {
         		nextToken(); 
         	 }
         	 
         	 insertOp(opPos, 2, OpCodes.OP_EQUALS);
         	 
         	 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

         	 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

     		 XPath3IdentityExpr xpathIdentityExpr1 = new XPath3IdentityExpr();        					         					         					 
     		 xpathIdentityExpr1.setXpathExprStr(str1);

     		 m_xpathIdentityExprList.add(xpathIdentityExpr1);
     		 
     		 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

         	 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

     		 XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
     		 xpathIdentityExpr2.setXpathExprStr(str2);

     		 m_xpathIdentityExprList.add(xpathIdentityExpr2);
     		 
     		 addPos += 2;
    	  }
    	  else {    		  
    		  insertOp(addPos, 2, OpCodes.OP_EQUALS);

    		  int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;                

    		  addPos = EqualityExpr(addPos);

    		  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                       m_ops.getOp(addPos + op1 + 1) + op1);

    		  addPos += 2;
    	  }
      }
      else if (tokenIs(Keywords.VC_EQ))
      {
        // XPath parse for value comparison operator "eq"
          
        nextToken();
        
        insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_EQUALS);

        int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        addPos = EqualityExpr(addPos);
        m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
        		m_ops.getOp(addPos + op1 + 1) + op1);
        addPos += 2;
      }
      else if (tokenIs(Keywords.VC_NE))
      {
        // XPath parse for value comparison operator "ne"
          
        nextToken();
        
        insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_NOT_EQUALS);

        int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        addPos = EqualityExpr(addPos);
        m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
          m_ops.getOp(addPos + op1 + 1) + op1);
        addPos += 2;
      }
    }

    return addPos;
  }

  /**
   * 
   * @returns an Object which is either a String, a Number, a Boolean, or a vector
   * of nodes.
   *
   * RelationalExpr  ::=  AdditiveExpr
   * | RelationalExpr '<' AdditiveExpr
   * | RelationalExpr '>' AdditiveExpr
   * | RelationalExpr '<=' AdditiveExpr
   * | RelationalExpr '>=' AdditiveExpr
   * | RelationalExpr 'to' AdditiveExpr
   * | RelationalExpr '||' AdditiveExpr
   * | RelationalExpr 'lt' AdditiveExpr
   * | RelationalExpr 'le' AdditiveExpr
   * | RelationalExpr 'gt' AdditiveExpr
   * | RelationalExpr 'ge' AdditiveExpr
   * | RelationalExpr 'is' AdditiveExpr
   * | RelationalExpr '<<' AdditiveExpr
   * | RelationalExpr '>>' AdditiveExpr
   * | RelationalExpr 'instance of' SequenceType
   *
   * @param addPos Position where expression is to be added, or -1 for append.
   *
   * @return the position at the end of the relational expression.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int RelationalExpr(int addPos) throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    if (-1 == addPos)
      addPos = opPos;
    
    if (tokenIs('(')) {
        if (isXPathGeneralRelationalComparisonWithSequence()) {
        	/**
        	 * XPath parse for general comparison relational operators
        	 * <, <=, >, >= , with XPath literal sequence constructor 
        	 * on rhs.
        	 */
        	
        	if (lookahead(')', 1) && lookahead(null, 2)) {
        	   // XPath relational operator's rhs is a literal 
        	   // empty sequence.
        		
        		insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
    			
    			m_xpathSequenceConstructor = new XPathSequenceConstructor();
    			
    			List<String> seqXPathItems = new ArrayList<String>();
    			seqXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);
    			
    			m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqXPathItems);                  

    			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    			return addPos;	
        		
        	}
        	
        	TokenQueuePosition prevTokenQueuePos = new 
        			                                     TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
        	nextToken();
        	
        	if (!tokenIs(')') && !lookahead(null, 1)) {
        		List<String> seqXPathItems = new ArrayList<String>();

        		while (m_token != null) {
        			List<String> xpathExprTokens = new ArrayList<String>();                 

        			xpathParseSequenceConstructorItemExpr(xpathExprTokens);

        			if (xpathExprTokens.size() > 0) {
        				String seqItemXPath = getXPathStrFromComponentParts(xpathExprTokens);
        				
        				if (seqItemXPath.endsWith(")")) {
        					seqItemXPath = seqItemXPath.substring(0, seqItemXPath.length());    
        				}    			                   

        				seqXPathItems.add(seqItemXPath);
        			}

        			if (m_token != null) {
        				nextToken();   
        			}
        		}

        		boolean isXPathParseOkToProceed = true;
        		int size1 = seqXPathItems.size();
        		
        		for (int idx = 0; idx < size1; idx++) {
        			String seqItemXPathExprStr = seqXPathItems.get(idx);
        			
        			if (m_isXPathPredicateParsingActive && (idx == (size1 - 1))) {
                       if (seqItemXPathExprStr.endsWith(")")) {
                    	  seqItemXPathExprStr = seqItemXPathExprStr.substring(0, seqItemXPathExprStr.length()-1);
                    	  seqXPathItems.set(idx, seqItemXPathExprStr);                	   
       				   } 
                    }
        			
        			char lParenChar = '(';
        			char rParenChar = ')';                 
        			boolean isStrHasBalancedParentheses = StringUtil.isStrHasBalancedParentheses(
        					                                                                    seqItemXPathExprStr, lParenChar, rParenChar);
        			if (!isStrHasBalancedParentheses) {
        				isXPathParseOkToProceed = false;
        				
        				break;
        			}
        		}

        		if (isXPathParseOkToProceed) {                  
        			if (m_isXPathPredicateParsingActive) {        			   
               		   m_tokenChar = ']';
               		   m_token = "]";
               	    }
               	    else {
                       nextToken();
               	    }
        			
        			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
        			
        			m_xpathSequenceConstructor = new XPathSequenceConstructor();                 
        			m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqXPathItems);                  

        			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
        					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

        			return addPos;
        		}
        		else {
        			restoreTokenQueueXPathParsePos(prevTokenQueuePos); 
        		}
        	}
        }
    }

    AdditiveExpr(-1);

    if (m_token != null)
    {
      if (tokenIs('<'))
      {    	      	    	     	      	  
    	nextToken();

        if (tokenIs('='))
        {
        	nextToken();

        	insertOp(addPos, 2, OpCodes.OP_LTE);
        	
        	if (tokenIs('E') || tokenIs('e')) {
               error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });  
            }
        	
        	if (lookahead(Keywords.XPATH_ARROW_OP, 1) || (tokenIs('$') && lookahead(Keywords.XPATH_ARROW_OP, 2))) {
        	   xpathParseArrowOpAfterRelnOp();
        	}
        }
        else if (tokenIs('<'))
        {
        	// XPath parse for node comparison operator "<<"

        	nextToken();

        	insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_NC_PRECEDE); 
        }
        else
        {
        	insertOp(addPos, 2, OpCodes.OP_LT);
        	
        	if (tokenIs('E') || tokenIs('e')) {
               error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });  
            }

        	if (lookahead(Keywords.XPATH_ARROW_OP, 1) || (tokenIs('$') && lookahead(Keywords.XPATH_ARROW_OP, 2))) {
        		xpathParseArrowOpAfterRelnOp();
        	}
        }

        int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        addPos = RelationalExpr(addPos);
        m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
          m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
        addPos += 2;
      }
      else if (tokenIs('>'))
      {
        nextToken();

        if (tokenIs('='))
        {
          nextToken();
          
          insertOp(addPos, 2, OpCodes.OP_GTE);
          
          if (tokenIs('E') || tokenIs('e')) {
         	 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });  
          }
          
          if (lookahead(Keywords.XPATH_ARROW_OP, 1) || (tokenIs('$') && lookahead(Keywords.XPATH_ARROW_OP, 2))) {
      		 xpathParseArrowOpAfterRelnOp();
      	  }
        }
        else if (tokenIs('>'))
        {
          // XPath parse for node comparison operator ">>"
          
          nextToken();
          
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_NC_FOLLOWS);
        }
        else
        {
          insertOp(addPos, 2, OpCodes.OP_GT);
          
          if (tokenIs('E') || tokenIs('e')) {
        	 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });  
          }
          
          if (lookahead(Keywords.XPATH_ARROW_OP, 1) || (tokenIs('$') && lookahead(Keywords.XPATH_ARROW_OP, 2))) {
      		 xpathParseArrowOpAfterRelnOp();
      	  }
        }

        int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        addPos = RelationalExpr(addPos);
        m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
          m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
        addPos += 2;
      }
      else if (tokenIs(Keywords.TO))
      {
          // XPath parse for range "to" expression    	     	  
          
          nextToken();
          
          if (lookahead('=', 1)) {
        	 nextToken();
        	 
        	 Lexer.resetXPathOpMap(m_expression, m_ops);
        	 
        	 ObjectVector tokenQueue = m_ops.getTokenQueue();
        	 int size1 = tokenQueue.size();
        	 
        	 StringBuffer strBuff = new StringBuffer();
        	 String str1 = null;
        	 String str2 = null;
        	 
        	 for (int idx = 0; idx < (m_queueMark - 1); idx++) {
        		Object obj1 = tokenQueue.elementAt(idx);
        		String str_a = getStrValueFromTokenObj(obj1);
        		
        		strBuff.append(str_a + " ");
        	 }
        	 
        	 str1 = (strBuff.toString()).trim(); 
        	 
        	 strBuff = new StringBuffer();
        	 
        	 for (int idx = m_queueMark; idx < size1; idx++) {
        		 Object obj1 = tokenQueue.elementAt(idx);
        		 String str_a = getStrValueFromTokenObj(obj1);

        		 strBuff.append(str_a + " "); 
        	 }
        	 
        	 str2 = (strBuff.toString()).trim();        	 
        	 
        	 while (m_token != null) {
        		nextToken(); 
        	 }
        	 
        	 insertOp(opPos, 2, OpCodes.OP_EQUALS);
        	 
        	 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        	 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);

    		 XPath3IdentityExpr xpathIdentityExpr1 = new XPath3IdentityExpr();        					         					         					 
    		 xpathIdentityExpr1.setXpathExprStr(str1);

    		 m_xpathIdentityExprList.add(xpathIdentityExpr1);
    		 
    		 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        	 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

    		 XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
    		 xpathIdentityExpr2.setXpathExprStr(str2);

    		 m_xpathIdentityExprList.add(xpathIdentityExpr2);
    		 
    		 addPos += 2;
          }
          else {
        	  if (tokenIs('(') && lookahead(')', 1)) {
        		  // An XPath expression is of the form, ... to (),
        		  // the result of which is an XPath empty sequence.

        		  consumeExpected('(');

        		  if (!m_isFunctionArgumentParse) {
        			  Lexer.resetXPathOpMap(m_expression, m_ops);

        			  xpathParseEmptyLiteralSequence();
        		  }
        		  else {
        			  List<String> seqOrArrayXPathItems = new ArrayList<String>();

        			  nextToken();                            

        			  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			  seqOrArrayXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

        			  m_xpathSequenceConstructor = new XPathSequenceConstructor();              
        			  m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);
        		  }
        	  }
        	  else {
        		  // $to (variable reference), @to (XML attribute reference) 
        		  // are valid XPath expressions.

        		  if (!(tokenIs('$') || tokenIs('@')) && lookahead(Keywords.TO, 1)) {
        			  error(XPATHErrorResources.ER_UNEXPECTED_TOKEN, new Object[]{ Keywords.TO, m_token });
        		  }

        		  insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_TO);

        		  int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        		  ExprSingle();

        		  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        				                                       m_ops.getOp(addPos + op1 + 1) + op1);
        	  }

        	  addPos += 2;
         }
      }
      else if (tokenIs(Keywords.STR_CONCAT))
      {
          // XPath parse for string concatenation operator "||"    	                      
    	  
    	  ObjectVector tokenQueue = m_ops.getTokenQueue();
          
          if (m_queueMark == 2) {        	 
        	 consumeExpected(Keywords.STR_CONCAT);
        	 
        	 if (lookahead(Keywords.TO, 1) && lookahead(Keywords.STR_CONCAT, 3)) {
        		 Lexer.resetXPathOpMap(m_expression, m_ops);
        		 
        		 insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_STR_CONCAT);
        		 
        		 Object obj1 = tokenQueue.elementAt(0);        		 
        		 String str2 = getStrValueFromTokenObj(obj1);
        		 
        		 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        		 str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

        		 XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
        		 xpathIdentityExpr2.setXpathExprStr(str2);

        		 m_xpathIdentityExprList.add(xpathIdentityExpr2);
        		 
        		 int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        		 String str1 = m_token + " ";

        		 nextToken();        	 
        		 str1 += m_token + " ";        	 
        		 nextToken();
        		 str1 += m_token + " ";        	 
        		 nextToken();
        		 str1 = str1.trim();

        		 appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

        		 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 

        		 XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
        		 xpathIdentityExpr.setXpathExprStr(str1);

        		 m_xpathIdentityExprList.add(xpathIdentityExpr);        		 
        		 
        		 m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                              m_ops.getOp(addPos + op1 + 1) + op1);
                 addPos += 2;
                 
                 consumeExpected(Keywords.STR_CONCAT);
        		 
        		 insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_STR_CONCAT);
        		 
        		 ExprSingle();
        		 
        		 m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                              m_ops.getOp(addPos + op1 + 1) + op1);
                 addPos += 2; 
        	 }
        	 else {
        		 insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_STR_CONCAT);

        		 int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        		 ExprSingle();

        		 m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        				                                      m_ops.getOp(addPos + op1 + 1) + op1);
        		 addPos += 2; 
        	 }
          }
          else {
        	  consumeExpected(Keywords.STR_CONCAT);
        	  
        	  insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_STR_CONCAT);
        	  
        	  int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	  ExprSingle();

        	  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        			                                       m_ops.getOp(addPos + op1 + 1) + op1);
        	  addPos += 2; 
          }
      }
      else if (tokenIs(Keywords.XPATH_ARROW_OP))
      {
          // XPath parse for arrow operator "=>"
    	  
          consumeExpected(Keywords.XPATH_ARROW_OP);

          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);
          
          if ((m_tokenChar == '$') && (lookahead('(', 2))) {
        	  // XPath parse for dynamic function call, and map &
        	  // array information lookup using function call syntax.

        	  xpathParseDynamicFuncCall(opPos);
        	  
        	  StringBuffer strBuff = new StringBuffer();
        	  String str2 = null;

        	  while (m_token != null) {        	  
        		  strBuff.append(m_token); 

        		  nextToken();
        	  }

        	  str2 = strBuff.toString();

        	  if (str2.length() > 0) {
        		  m_arrowOpRemainingXPathExprStr = str2; 
        	  }
          }
          else if ((m_tokenChar == '(') && (lookahead('$', 1)) && (lookahead(')', 3))) {
        	  // XPath parse for dynamic function call, and map &
        	  // array information lookup using function call syntax.
        	  
        	  // An XPath dynamic function call like, ($funcName)(..),
        	  // which is equivalent to $funcName(..)

        	  xpathParseDynamicFuncCall(opPos);
        	  
        	  StringBuffer strBuff = new StringBuffer();
        	  String str2 = null;

        	  while (m_token != null) {        	  
        		  strBuff.append(m_token); 

        		  nextToken();
        	  }

        	  str2 = (strBuff.toString()).trim();

        	  if (str2.length() > 0) {
        		  m_arrowOpRemainingXPathExprStr = str2; 
        	  }
          }
          else if (tokenIs('(')) {
        	  StringBuffer strBuff = new StringBuffer();
        	  String str1 = null;
        	  
        	  boolean isXPathExprOk = false;
        	  
        	  while (m_token != null) {
        		 strBuff.append(m_token + " ");
        		 str1 = (strBuff.toString()).trim();
        		 
        		 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
        			 isXPathExprOk = true;
        			 
        			 consumeExpected(')');
        			 
        			 str1 = (str1.substring(1, str1.length() - 1)).trim();
        			 
        			 break;
        		 }
        		 
        		 nextToken();
        	  }
        	  
        	  if (isXPathExprOk) {        		  
        		  appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

            	  List<String> seqConstructorXPathParts = new ArrayList<String>();
            	  seqConstructorXPathParts.add(str1);

            	  XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
            	  xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);
            	  
            	  m_xpathSequenceConstructor = xPathSeqConstructor;             	              	  
        		  
        		  strBuff = new StringBuffer();
        		  String str2 = null;

        		  while (m_token != null) {        	  
        			  strBuff.append(m_token); 

        			  nextToken();
        		  }

        		  str2 = strBuff.toString();

        		  if (str2.length() > 0) {
        			  m_arrowOpRemainingXPathExprStr = str2; 
        		  } 
        		  
        		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
							                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
        	  }        	          	  
          }
          else {
        	  FunctionCall();
        	  
        	  if (tokenIs(Keywords.XPATH_SIMPLE_MAP_OP)) {
        		 // XPath operator precedence for "=>" is less than "!"
        		  
        		 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ Keywords.XPATH_SIMPLE_MAP_OP }); 
        	  }

        	  StringBuffer strBuff = new StringBuffer();
        	  String str2 = null;

        	  while (m_token != null) {        	  
        		  strBuff.append(m_token); 

        		  nextToken();
        	  }

        	  str2 = strBuff.toString();

        	  if (str2.length() > 0) {
        		  m_arrowOpRemainingXPathExprStr = str2; 
        	  } 
          }                    
      }
      else if (tokenIs(Keywords.VC_LT))
      {
          // XPath parse for value comparison operator "lt"
          
          nextToken();
        
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_LT);

          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

          addPos = RelationalExpr(addPos);
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.VC_GT))
      {
          // XPath parse for value comparison operator "gt"
          
          nextToken();
        
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_GT);

          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

          addPos = RelationalExpr(addPos);
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.VC_LE))
      {
          // XPath parse for value comparison operator "le"
          
          nextToken();
        
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_LE);

          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

          addPos = RelationalExpr(addPos);
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.VC_GE))
      {
          // XPath parse for value comparison operator "ge"
          
          nextToken();
        
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_VC_GE);

          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

          addPos = RelationalExpr(addPos);
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.IS))
      {
          // XPath parse for node comparison operator "is"
          
          nextToken();
        
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_IS);

          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

          addPos = RelationalExpr(addPos);
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
             m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.INSTANCE) && lookahead(Keywords.OF, 1)) {
          // XPath parse for "instance of" expression    	  
          
          consumeExpected(Keywords.INSTANCE);
          consumeExpected(Keywords.OF);
          
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_INSTANCE_OF);
          
          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;           
          
          m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false); 
          
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                  m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }      
      else if (tokenIs(Keywords.CAST) && lookahead(Keywords.AS, 1)) {
          // XPath parse for "cast as" expression    	  
          
          consumeExpected(Keywords.CAST);
          consumeExpected(Keywords.AS);
          
          if (lookahead(Keywords.TREAT, 3)) {
        	  // An XPath 3.1 'cast as' expression is followed,
        	  // by an XPath 3.1 'treat as' expression.
        	  
        	  Lexer.resetXPathOpMap(m_expression, m_ops);
        	  
        	  insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_TREAT_AS);
        	  
        	  int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
        	  
        	  nextToken();        	  
        	  nextToken();
        	  nextToken();
        	  
        	  StringBuffer strBuff = new StringBuffer();
        	  String str1 = null;
        	  String str2 = null;
        	  
        	  ObjectVector tokenQueue = m_ops.getTokenQueue();
        	  
        	  int size1 = tokenQueue.size(); 
        	  
        	  for (int idx = 0; idx < (m_queueMark - 1); idx++) {
        		  Object obj1 = tokenQueue.elementAt(idx);

        		  str1 = getStrValueFromTokenObj(obj1);

        		  strBuff.append(str1 + " ");
        	  }
        	  
        	  str1 = (strBuff.toString()).trim(); 
        	  
        	  consumeExpected(Keywords.TREAT);
        	  consumeExpected(Keywords.AS);
        	  
        	  strBuff = new StringBuffer();
        	  
        	  for (int idx = (m_queueMark - 1); idx < size1; idx++) {
        		  Object obj1 = tokenQueue.elementAt(idx);

        		  str2 = getStrValueFromTokenObj(obj1);

        		  strBuff.append(str2 + " ");

        		  nextToken();
        		  nextToken();
        	  }
        	  
        	  str2 = (strBuff.toString()).trim();
        	  
        	  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

          	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 

          	  XPath3IdentityExpr xpathIdentityExpr1 = new XPath3IdentityExpr();        					         					         					 
          	  xpathIdentityExpr1.setXpathExprStr(str1);
				 
			  m_xpathIdentityExprList.add(xpathIdentityExpr1);
			  
			  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

          	  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

          	  XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
          	  xpathIdentityExpr2.setXpathExprStr(str2);          	  
          	  xpathIdentityExpr2.setIsSequenceType(true);
				 
			  m_xpathIdentityExprList.add(xpathIdentityExpr2);
			  
			  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                           m_ops.getOp(addPos + op1 + 1) + op1);
			  
			  addPos += 2;
          }
          else {
        	  insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_CAST_AS);

        	  int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	  m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false);

        	  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        			                                       m_ops.getOp(addPos + op1 + 1) + op1);
        	  addPos += 2;
          }
      }
      else if (tokenIs(Keywords.CASTABLE) && lookahead(Keywords.AS, 1)) {
          // XPath parse for "castable as" expression    	  
          
          consumeExpected(Keywords.CASTABLE);
          consumeExpected(Keywords.AS);
          
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_CASTABLE_AS);
          
          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;
          
          m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false); 
          
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                  m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
      else if (tokenIs(Keywords.TREAT) && lookahead(Keywords.AS, 1)) {
          // XPath parse for "treat as" expression    	  
          
          consumeExpected(Keywords.TREAT);
          consumeExpected(Keywords.AS);
          
          insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_TREAT_AS);
          
          int op1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;          
          
          m_xpathSequenceTypeExpr = xpathParseSequenceTypeExpr(false); 
          
          m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                  m_ops.getOp(addPos + op1 + 1) + op1);
          addPos += 2;
      }
    }

    return addPos;
  }

  /**
   * Method definition, to check whether, there's an XPath parse for general 
   * comparison using XPath operators <, <=, >, >=.
   */
  private boolean isXPathGeneralRelationalComparisonWithSequence() {
	  return ("<".equals(getTokenRelative(-2)) || 
			                           (Keywords.EQUAL.equals(getTokenRelative(-2)) && "<".equals(getTokenRelative(-3)))) ||
			                           (">".equals(getTokenRelative(-2)) || 
					                   (Keywords.EQUAL.equals(getTokenRelative(-2)) && ">".equals(getTokenRelative(-3))));
  }

  /**
   * This has to handle construction of the operations so that they are evaluated
   * in pre-fix order.  So, for 9+7-6, instead of |+|9|-|7|6|, this needs to be
   * evaluated as |-|+|9|7|6|.
   *
   * AdditiveExpr  ::=  MultiplicativeExpr
   * | AdditiveExpr '+' MultiplicativeExpr
   * | AdditiveExpr '-' MultiplicativeExpr
   *
   *
   * @param addPos Position where expression is to be added, or -1 for append.
   *
   * @return the position at the end of the equality expression.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int AdditiveExpr(int addPos) throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    if (-1 == addPos)
      addPos = opPos;

    MultiplicativeExpr(-1);

    if (m_token != null)
    {
      if (tokenIs(Keywords.PLUS))
      {    	  
    	nextToken();
                                
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.PLUS, "second" });	
        }
        
        boolean isArithmeticPlus = true;
        
        if (tokenIs(Keywords.MINUS)) {
           // An arithmetic '+' followed by '-', results with 
           // arithmetic '-'.
        	                      
           insertOp(addPos, 2, OpCodes.OP_MINUS);
           
           nextToken();
           
           isArithmeticPlus = false;
        }
        else {
           insertOp(addPos, 2, OpCodes.OP_PLUS);
        }
        
        if (tokenIs('(')) {
        	if (isArithmeticPlus) {
               addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_PLUS);
        	}
        	else {
        	   addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_MINUS);
        	}
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = AdditiveExpr(addPos);

        	m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        	  m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
        	addPos += 2;
        }                
      }
      else if (tokenIs(Keywords.MINUS))
      {
        nextToken();
        
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.MINUS, "second" });	
        }
        
        boolean isArithmeticPlus = false;
        
        if (tokenIs(Keywords.MINUS)) {
           // An arithmetic '-' followed by '-', results with 
           // arithmetic '+'.
        	
           insertOp(addPos, 2, OpCodes.OP_PLUS);
           
           nextToken();
           
           isArithmeticPlus = true;
        }
        else {
           insertOp(addPos, 2, OpCodes.OP_MINUS);
        }
        
        if (tokenIs('(')) {
        	if (!isArithmeticPlus) {
               addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_MINUS);
        	}
        	else {
        	   addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_PLUS);
        	}
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = AdditiveExpr(addPos);

        	m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
        	  m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
        	addPos += 2;
        }
      }
    }

    return addPos;
  }

  /**
   * This has to handle construction of the operations so that they are evaluated
   * in pre-fix order.  So, for 9+7-6, instead of |+|9|-|7|6|, this needs to be
   * evaluated as |-|+|9|7|6|.
   *
   * MultiplicativeExpr  ::=  UnaryExpr
   * | MultiplicativeExpr '*' UnaryExpr
   * | MultiplicativeExpr 'div' UnaryExpr
   * | MultiplicativeExpr 'idiv' UnaryExpr
   * | MultiplicativeExpr 'mod' UnaryExpr
   * | MultiplicativeExpr 'quo' UnaryExpr
   *
   * @param addPos Position where expression is to be added, or -1 for append.
   *
   * @return the position at the end of the equality expression.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int MultiplicativeExpr(int addPos) throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    if (-1 == addPos)
      addPos = opPos;

    UnaryExpr();

    if (m_token != null)
    {
      if (tokenIs(Keywords.MULT))
      {
        nextToken();
        
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.NODETYPE_ANYELEMENT_STRING, "second" });
        }
        
        insertOp(addPos, 2, OpCodes.OP_MULT);
        
        if (tokenIs('(')) {
            addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_MULT);
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = MultiplicativeExpr(addPos);
            m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
            addPos += 2;
        }
      }
      else if (tokenIs(Keywords.DIV))
      {
        nextToken();
        
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.DIV, "second" });
        }
        
        insertOp(addPos, 2, OpCodes.OP_DIV);
        
        if (tokenIs('(')) {
            addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_DIV);
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = MultiplicativeExpr(addPos);
            m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
            addPos += 2;
        }
      }
      else if (tokenIs(Keywords.IDIV))
      {
        nextToken();
        
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.IDIV, "second" });
        }
        
        insertOp(addPos, 2, OpCodes.XPath3OpCodes.OP_IDIV);

        if (tokenIs('(')) {
            addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.XPath3OpCodes.OP_IDIV);
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = MultiplicativeExpr(addPos);
            m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
            addPos += 2;
        }
      }
      else if (tokenIs(Keywords.MOD))
      {
        nextToken();
        
        if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
           error(XPATHErrorResources.ER_CANNOT_APPLY_FUNC, new Object[]{ Keywords.MOD, "second" });
        }
        
        insertOp(addPos, 2, OpCodes.OP_MOD);

        if (tokenIs('(')) {
            addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_MOD);
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = MultiplicativeExpr(addPos);
            m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
            addPos += 2;
        }
      }
      else if (tokenIs("quo"))
      {
        nextToken();
        
        insertOp(addPos, 2, OpCodes.OP_QUO);

        if (tokenIs('(')) {
            addPos = xpathParseSequenceFirstOperand(addPos, OpCodes.OP_QUO);
        }
        else {
        	int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

        	addPos = MultiplicativeExpr(addPos);
            m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH,
              m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
            addPos += 2;
        }
      }
    }

    return addPos;
  }

  /**
   *
   * UnaryExpr  ::=  NodeCombiningExpr
   * | '-' UnaryExpr
   * | '+' UnaryExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void UnaryExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    
    boolean isUnary = false;
    
    if (m_tokenChar == '-')
    {    	    	    	    	
    	nextToken();    	    	
    	
    	if (lookahead('[', 1)) {
    		// An XPath 3.1 predicate has higher precedence, 
    		// than XPath unary minus.
    		
    		appendOp(2, OpCodes.OP_NEG);
    		
    		StringBuffer strBuff = new StringBuffer();
            String str1 = null;
            
            String errTokenStr = m_token + "[";
            
            strBuff.append(m_token);
            
            nextToken();                         
            
            boolean isXpathExprOk = false;
            
            while (m_token != null) {
               strBuff.append(m_token + " ");
               str1 = (strBuff.toString()).trim();
               
               if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')) {
            	   consumeExpected(']');
            	   
            	   isXpathExprOk = true;
            	   
            	   break;
               }
               
               nextToken();
            }
            
            if (isXpathExprOk) {
            	appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

            	str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 

            	XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
				xpathIdentityExpr.setXpathExprStr(str1);
				 
				m_xpathIdentityExprList.add(xpathIdentityExpr);
            }
            else {
            	error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ errTokenStr + " ..." });
            }
    	}
    	else if (lookahead(Keywords.XPATH_SIMPLE_MAP_OP, 1) && !lookahead('=', 2)) {
    		// An XPath 3.1 simple map operator has higher precedence, 
    		// than XPath unary minus.
    		
    		appendOp(2, OpCodes.OP_NEG);

    		StringBuffer strBuff = new StringBuffer();
    		String str1 = null;

    		String errTokenStr = m_token + "!";
    		strBuff.append(m_token);

    		nextToken();
    		strBuff.append(m_token + " ");
    		nextToken();
    		strBuff.append(m_token + " ");
    		
    		boolean isXpathFuncCall = false;
    		
    		if ((lookahead(':', 1) && lookahead('(', 3)) || lookahead('(', 1)) {
    		   isXpathFuncCall = true;
    		}

    		boolean isXpathExprOk = false;

    		if (isXpathFuncCall) {
    			while (m_token != null) {    				
    				str1 = (strBuff.toString()).trim();

    				if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')) {
    					consumeExpected(')');

    					isXpathExprOk = true;

    					break;
    				}

    				nextToken();
    				
    				strBuff.append(m_token + " ");
    			}
    		}

    		if (isXpathExprOk) {
    			appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    			str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 

    			XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
				xpathIdentityExpr.setXpathExprStr(str1);
				 
				m_xpathIdentityExprList.add(xpathIdentityExpr);
    		}
    		else {
    			error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ errTokenStr + " ..." });
    		}
    	}
    	else {
    		/**
    		 * An XPath unary operator '-' followed by, sequence of
    		 * consecutive XPath unary operators '-', '+' may change 
    		 * the effective sign of XPath unary operator as '-', or '+'.
    		 */

    		boolean isXPathUnaryMinus = true;

    		while (m_token != null) {
    			if (!(tokenIs(Keywords.MINUS) || tokenIs(Keywords.PLUS))) {
    				break; 
    			}
    			else if (tokenIs(Keywords.MINUS)) {
    				if (isXPathUnaryMinus) {
    					isXPathUnaryMinus = false;
    				}
    				else {
    					isXPathUnaryMinus = true;
    				}
    			}

    			nextToken();
    		}

    		if (isXPathUnaryMinus) {
    			appendOp(2, OpCodes.OP_NEG);
    		}
    		else {
    			appendOp(2, OpCodes.XPath3OpCodes.OP_POS);
    		}    		
    	}
    	
    	isUnary = true;
    }
    else if (m_tokenChar == '+')
    {
    	nextToken();
    	
    	/**
    	 * An XPath unary operator '+' followed by, sequence of
    	 * consecutive XPath unary operators '+', '-' may change 
    	 * the effective sign of XPath unary operator as '+', or '-'.
    	 */

    	boolean isXPathUnaryPlus = true;

    	while (m_token != null) {
    		if (!(tokenIs(Keywords.MINUS) || tokenIs(Keywords.PLUS))) {
    			break; 
    		}
    		else if (tokenIs(Keywords.MINUS)) {
    			if (isXPathUnaryPlus) {
    				isXPathUnaryPlus = false;
    			}
    			else {
    				isXPathUnaryPlus = true;
    			}
    		}

    		nextToken();
    	}

    	if (isXPathUnaryPlus) {
    	   appendOp(2, OpCodes.XPath3OpCodes.OP_POS);
    	}
    	else {
    	   appendOp(2, OpCodes.OP_NEG);
    	}

    	isUnary = true;
    }

    if (m_token != null) {
       NodeCombiningExpr();
    }

    if (isUnary)
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   *
   * StringExpr  ::=  Expr
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void StringExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    appendOp(2, OpCodes.OP_STRING);
    
    Expr();

    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   *
   *
   * StringExpr  ::=  Expr
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void BooleanExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    appendOp(2, OpCodes.OP_BOOL);
    
    Expr();

    int opLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos;

    if (opLen == 2)
    {
      error(XPATHErrorResources.ER_BOOLEAN_ARG_NO_LONGER_OPTIONAL, null);  //"boolean(...) argument is no longer optional with 19990709 XPath draft.");
    }

    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, opLen);
  }

  /**
   *
   *
   * NumberExpr  ::=  Expr
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void NumberExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    appendOp(2, OpCodes.OP_NUMBER);
    
    Expr();

    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   * The context of the right hand side expressions is the context of the
   * left hand side expression. The results of the right hand side expressions
   * are node sets. The result of the left hand side expr is the 
   * union/intersection/difference of the results of the right hand side 
   * expressions.
   *
   * NodeCombiningExpr    ::=    PathExpr
   * |                           NodeCombiningExpr '|' PathExpr
   * |                           NodeCombiningExpr 'union' PathExpr
   * |                           NodeCombiningExpr 'intersect' PathExpr
   * |                           NodeCombiningExpr 'except' PathExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void NodeCombiningExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    
    boolean continueOrLoop = true;
    boolean isNodeCombiningExpr = false;

    do 
    {      
    	String prevToken = getTokenRelative(-2);
    	
    	if (isTokenNodeCombining(prevToken) && tokenIs('(')) {
    		TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    		
    		StringBuffer seqExprStrBuff = new StringBuffer();
    		
    		while (m_token != null) {
    			seqExprStrBuff.append(m_token);
    			nextToken();
    		}    	      	  

    		String seqExprStr = seqExprStrBuff.toString();
    		
    		if (seqExprStr.contains(",")) {
    			XslTransformData.m_xpathNodeCombiningExprRhsStrBuff = seqExprStrBuff;

    			int tokenQueueSize = m_ops.m_tokenQueue.size();
    			
    			for (int idx = (prevTokenQueuePos.getQueueMark() - 1); idx < tokenQueueSize; idx++) {
    				m_ops.m_tokenQueue.removeElementAt(idx);  
    			}

    			m_queueMark = prevTokenQueuePos.getQueueMark();
    			
    			// Transforming an XPath expression like (a,b) to a variable reference.
    			// With this, an XPath expression like '* except (a,b)' is evaluated at run-time 
    			// as '* except $varName' where the variable's value at run-time is retrieved
    			// from the class field XslTransformSharedDatastore.xpathNodeCombiningExprRhsStrBuff.
    			
    			m_ops.m_tokenQueue.addElement("$");
    			String tempVarName = "v1_" + System.currentTimeMillis();  // Producing a reliable random variable name string
    			m_ops.m_tokenQueue.addElement(tempVarName);
    			m_token = "$";
    			m_tokenChar = '$';
    		}
    		else {    		
    		    restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		}
    	}
    	
    	PathExpr();

    	if ((tokenIs('|') && !tokenIs(Keywords.STR_CONCAT)) || tokenIs(Keywords.UNION)) {    		
    		if (lookahead('(', 1) && lookahead(')', 2)) {
    		   /**
    		    * An XPath expression is like, .... | (), therefore
    		    * we don't need to process XPath union operator
    		    * ('|', 'union').
    		    */
    			
    		   nextToken();
    		   
    		   consumeExpected('(');
    		   consumeExpected(')');
    		   
    		   break;
    		}
    		    		
    		if (!isNodeCombiningExpr) {
    			isNodeCombiningExpr = true;    			    			

    			insertOp(opPos, 2, OpCodes.OP_UNION);
    			
    			ObjectVector tokenQueue = m_ops.getTokenQueue();
             	int size1 = tokenQueue.size();
             	
             	StringBuffer strBuf1 = new StringBuffer();
             	
    			for (int idx = 0; idx < (m_queueMark - 1); idx++) {
    				String str1 = (tokenQueue.elementAt(idx)).toString();
    				
    				if (!(Constants.ELEMNAME_PI_STRING).equals(str1)) {
      				   strBuf1.append(str1 + " ");
      				}
      				else {
      				   String temp1 = strBuf1.toString();
      				   temp1 = temp1.substring(0, temp1.length() - 1);
      				   
      				   strBuf1 = new StringBuffer();
      				   
      				   strBuf1.append(temp1 + " ");
      				   strBuf1.append(str1 + " ");	
      				}
    			}

    			m_xpath_union_lstr = (strBuf1.toString()).trim();
    			
    			m_xpath_union_lstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_union_lstr);

    			StringBuffer strBuf2 = new StringBuffer();
    			
                for (int idx = m_queueMark; idx < size1; idx++) {
                	String str2 = (tokenQueue.elementAt(idx)).toString();
                	
                	if (!(Constants.ELEMNAME_PI_STRING).equals(str2)) {
                		strBuf2.append(str2 + " ");
                	}
                	else {
                		String temp1 = strBuf2.toString();
                		temp1 = temp1.substring(0, temp1.length() - 1);
                		
                		strBuf2 = new StringBuffer();
                		
                		strBuf2.append(temp1 + " ");
                		strBuf2.append(str2 + " ");	
                	}
    			}
                
                m_xpath_union_rstr = (strBuf2.toString()).trim();
                
                m_xpath_union_rstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_union_rstr);
    		}

    		nextToken();
    	}
    	else if (tokenIs(Keywords.INTERSECT)) {
    		if (lookahead('(', 1) && lookahead(')', 2)) {
     		    // An XPath expression is like, .... intersect ()
     			
    			consumeExpected(Keywords.INTERSECT);

    			consumeExpected('(');
    			consumeExpected(')');

    			// Result for this, XPath 3.1 "intersect" operator
    			// is an xdm empty sequence.

    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    			List<String> seqOrArrayXPathItems = new ArrayList<String>();

    			seqOrArrayXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

    			m_xpathSequenceConstructor = new XPathSequenceConstructor();              
    			m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);

    			break;
     		}
    		
    		if (!isNodeCombiningExpr) {
    			isNodeCombiningExpr = true;

    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_INTERSECT);
    			
    			ObjectVector tokenQueue = m_ops.getTokenQueue();
             	int size1 = tokenQueue.size();
             	
             	StringBuffer strBuf1 = new StringBuffer();
             	
    			for (int idx = 0; idx < (m_queueMark - 1); idx++) {
    				String str1 = (tokenQueue.elementAt(idx)).toString();
    				
    				if (!(Constants.ELEMNAME_PI_STRING).equals(str1)) {
      				   strBuf1.append(str1 + " ");
      				}
      				else {
      				   String temp1 = strBuf1.toString();
      				   temp1 = temp1.substring(0, temp1.length() - 1);
      				   
      				   strBuf1 = new StringBuffer(); 
      				   
      				   strBuf1.append(temp1);
      				   strBuf1.append(str1);	
      				}
    			}
    			
    			m_xpath_intersect_lstr = (strBuf1.toString()).trim();
    			
    			m_xpath_intersect_lstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_intersect_lstr); 
    			
    			StringBuffer strBuf2 = new StringBuffer();
    			
                for (int idx = m_queueMark; idx < size1; idx++) {
                	String str2 = (tokenQueue.elementAt(idx)).toString();
                	
                	if (!(Constants.ELEMNAME_PI_STRING).equals(str2)) {
                		strBuf2.append(str2 + " ");
                	}
                	else {
                		String temp1 = strBuf2.toString();
                		temp1 = temp1.substring(0, temp1.length() - 1);
                		
                		strBuf2 = new StringBuffer();
                		
                		strBuf2.append(temp1);
                		strBuf2.append(str2);	
                	}
    			}
                
                m_xpath_intersect_rstr = (strBuf2.toString()).trim();
                
                m_xpath_intersect_rstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_intersect_rstr);
    		}

    		nextToken();  
    	}
    	else if (tokenIs(Keywords.EXCEPT)) {
    		if (lookahead('(', 1) && lookahead(')', 2)) {
     		   /**
     		    * An XPath expression is like, .... except (), therefore
     		    * we don't need to process XPath 'except' operator
     		    */
     			
    		   consumeExpected(Keywords.EXCEPT);
     		   
     		   consumeExpected('(');
     		   consumeExpected(')');
     		   
     		   break;
     		}
    		
    		if (!isNodeCombiningExpr) {
    			isNodeCombiningExpr = true;

    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_EXCEPT);
    			
    			ObjectVector tokenQueue = m_ops.getTokenQueue();
             	int size1 = tokenQueue.size();
             	
             	StringBuffer strBuf1 = new StringBuffer();
             	
    			for (int idx = 0; idx < (m_queueMark - 1); idx++) {
    				String str1 = (tokenQueue.elementAt(idx)).toString();
    				
    				if (!(Constants.ELEMNAME_PI_STRING).equals(str1)) {
      				   strBuf1.append(str1 + " ");
      				}
      				else {
      				   String temp1 = strBuf1.toString();
      				   temp1 = temp1.substring(0, temp1.length() - 1);
      				   
      				   strBuf1 = new StringBuffer(); 
      				   
      				   strBuf1.append(temp1 + " ");
      				   strBuf1.append(str1 + " ");	
      				}
    			}
    			
    			m_xpath_except_lstr = (strBuf1.toString()).trim();
    			
    			m_xpath_except_lstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_except_lstr); 
    			
    			StringBuffer strBuf2 = new StringBuffer();
    			
                for (int idx = m_queueMark; idx < size1; idx++) {
                	String str2 = (tokenQueue.elementAt(idx)).toString();
                	
                	if (!(Constants.ELEMNAME_PI_STRING).equals(str2)) {
                		strBuf2.append(str2 + " ");
                	}
                	else {
                		String temp1 = strBuf2.toString();
                		temp1 = temp1.substring(0, temp1.length() - 1);
                		
                		strBuf2 = new StringBuffer();
                		
                		strBuf2.append(temp1 + " ");
                		strBuf2.append(str2 + " ");	
                	}
    			}
                
                m_xpath_except_rstr = (strBuf2.toString()).trim();
                
                m_xpath_except_rstr = StringUtil.xmlNsSeparatorWhitespaceNormalization(m_xpath_except_rstr);
    		}

    		nextToken();
    	}
    	else {
    		break;
    	}
    }
    while (continueOrLoop);

    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   * PathExpr  ::=  LocationPath
   * | FilterExpr
   * | FilterExpr '/' RelativeLocationPath
   * | FilterExpr '//' RelativeLocationPath
   *
   * @throws XSLProcessorException thrown if the active ProblemListener and XPathContext decide
   * the error condition is severe enough to halt processing.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void PathExpr() throws javax.xml.transform.TransformerException
  {

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  int filterExprMatch = FilterExpr();        

	  if (filterExprMatch != FILTER_MATCH_FAILED)
	  {		            
		  // If FilterExpr had Predicates, a OP_LOCATIONPATH opcode would already
		  // have been inserted.
		  boolean locationPathStarted = (filterExprMatch==FILTER_MATCH_PREDICATES);

		  if (tokenIs('/'))
		  {
			  nextToken();

			  if (!locationPathStarted)
			  {
				  insertOp(opPos, 2, OpCodes.OP_LOCATIONPATH);

				  locationPathStarted = true;
			  }

			  if (!RelativeLocationPath())
			  {
				  // "Relative location path expected following '/' or '//'"
				  error(XPATHErrorResources.ER_EXPECTED_REL_LOC_PATH, null);
			  }
		  }

		  if (locationPathStarted)
		  {
			  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
			  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
					  									  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
		  }
	  }
	  else
	  {
		  LocationPath();
	  }
  }

  /**
   *
   *
   * FilterExpr  ::=  PrimaryExpr
   * | FilterExpr Predicate
   *
   * @throws XSLProcessorException thrown if the active ProblemListener and XPathContext decide
   * the error condition is severe enough to halt processing.
   *
   * @return  FILTER_MATCH_PREDICATES, if this method successfully matched a
   *          FilterExpr with one or more Predicates;
   *          FILTER_MATCH_PRIMARY, if this method successfully matched a
   *          FilterExpr that was just a PrimaryExpr; or
   *          FILTER_MATCH_FAILED, if this method did not match a FilterExpr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int FilterExpr() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    int filterMatch;
    
    boolean xpathPrimaryExpr = PrimaryExpr();
    
    if (xpathPrimaryExpr) {
       if (tokenIs(":=")) {
    	  error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ ":=" });  
       }
    }

    if (xpathPrimaryExpr)
    {
      if (tokenIs('['))
      {
        insertOp(opPos, 2, OpCodes.OP_LOCATIONPATH);

        while (tokenIs('['))
        {
          Predicate();
        }

        filterMatch = FILTER_MATCH_PREDICATES;
      }
      else
      {
        filterMatch = FILTER_MATCH_PRIMARY;
      }
    }
    else
    {
      filterMatch = FILTER_MATCH_FAILED;
    }

    return filterMatch;
    
  }

  /**
   *
   * PrimaryExpr  ::=  VariableReference
   * | '(' Expr ')'
   * | Literal
   * | VarRef ArgumentList
   * | Number
   * | FunctionCall
   * | FunctionItemExpr
   *
   * @return true if this method successfully matched a PrimaryExpr
   *
   * @throws javax.xml.transform.TransformerException
   *
   */
  protected boolean PrimaryExpr() throws javax.xml.transform.TransformerException
  {

    boolean matchFound = false;
    
    TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    
    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    if ((m_tokenChar == '\'') || (m_tokenChar == '"'))
    {
      appendOp(2, OpCodes.OP_LITERAL);
      
      Literal(false);

      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

      matchFound = true;
    }
    else if ((m_tokenChar == '$') && (lookahead('(', 2))) {
       // XPath parse for dynamic function call, and map &
       // array information lookup using function call syntax.
                     
       xpathParseDynamicFuncCall(opPos);
       
       matchFound = true;
    }
    else if ((m_tokenChar == '$') && (lookahead('?', 2))) {
       // XPath parse for unary lookup operator, for xdm map 
       // & array references.       
       
       // For e.g, $map1?a (get xdm map entry value, for key named 'a'), 
       // $array1?3 (get xdm item for array index 3).
    	
       // We translate these XPath expression syntax, to a 
       // compiled form, for XPath dynamic function call.
        
       nextToken();  // consume '$'
        
       String funcRefVarName = m_token;
       List<String> argList = new ArrayList<>();
       
       nextToken();
       consumeExpected('?');
       
       StringBuffer strBuff = new StringBuffer();
       
       String opTokenStr = null;
       
       while (m_token != null) {
    	  if (tokenIs(Keywords.VC_EQ) || tokenIs(Keywords.VC_NE) || tokenIs(Keywords.VC_LT) 
    			                      || tokenIs(Keywords.VC_LE) || tokenIs(Keywords.VC_GT) 
    			                      || tokenIs(Keywords.VC_GE)) {
    		 opTokenStr = m_token;
    		 
    		 break;
    	  }
    	  
    	  strBuff.append(m_token);
    	  
    	  nextToken();
       }
       
       String str1 = strBuff.toString();        
       argList.add(str1);                    

       if ((Keywords.VC_EQ).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_EQUALS);

    	   consumeExpected(Keywords.VC_EQ);
       }
       else if ((Keywords.VC_NE).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_NOT_EQUALS);

    	   consumeExpected(Keywords.VC_NE);
       }
       else if ((Keywords.VC_LT).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LT);

    	   consumeExpected(Keywords.VC_LT);
       }
       else if ((Keywords.VC_LE).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LE);

    	   consumeExpected(Keywords.VC_LE);
       }
       else if ((Keywords.VC_GT).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GT);

    	   consumeExpected(Keywords.VC_GT);
       }
       else if ((Keywords.VC_GE).equals(opTokenStr)) {
    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GE);

    	   consumeExpected(Keywords.VC_GE);
       }

       appendOp(2, OpCodes.XPath3OpCodes.OP_DYNAMIC_FUNCTION_CALL);

       XPathDynamicFunctionCall xpathDynamicFunctionCall = new XPathDynamicFunctionCall();

       xpathDynamicFunctionCall.setFuncRefVarName(funcRefVarName);
       xpathDynamicFunctionCall.setIsFromUnaryLookupEvaluation(true);
       xpathDynamicFunctionCall.setArgList(argList);

       m_xpathDynamicFunctionCallList.add(xpathDynamicFunctionCall); 
       
       if (m_token != null) {
          ExprSingle();
       }
       
       m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                   m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

       matchFound = true;
    }
    else if ((m_tokenChar == '$') && lookahead(Keywords.XPATH_SIMPLE_MAP_OP, 2)) {    	    	    	
    	StringBuffer strBuff = new StringBuffer();
    	
    	String str1 = null;
    	String str2 = null;
    	    	
    	while (m_token != null) {
    	   strBuff.append(m_token + " ");
    	   str1 = (strBuff.toString()).trim();
    	   
    	   if (tokenIs(Keywords.XPATH_ARROW_OP)) {    		       		       		       		  
    		  str1 = str1.substring(0, str1.length() - 2);    		  
    		  
    		  consumeExpected(Keywords.XPATH_ARROW_OP);
    		  
    		  matchFound = true;
    		  
    		  strBuff = new StringBuffer();
    		  
    		  while (m_token != null) {
    			 strBuff.append(m_token + " ");
    	    	 str2 = (strBuff.toString()).trim();
    	    	 
    	    	 nextToken();
    		  }
    	   }
    	   
    	   nextToken();
    	}
    	
    	if (matchFound) {
    		appendOp(2, OpCodes.XPath3OpCodes.OP_ARROW);
    		
    		str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    		str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    		
    		m_xpath_arrow_left_str = str1;
    		m_xpath_arrow_right_str = str2;

    		return matchFound; 
    	}
    	else {
    	    restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    	}
    }
    
    if (!matchFound) {
    	if (m_tokenChar == '$')
    	{
    		nextToken();  // consume '$'

    		appendOp(2, OpCodes.OP_VARIABLE);

    		(XslTransformData.m_xsl_variable_qname_list).add(new org.apache.xml.utils.QName(m_token));

    		QName();

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		matchFound = true;
    	}
    	else if (m_tokenChar == '(')
    	{
    		nextToken();

    		appendOp(2, OpCodes.OP_GROUP);

    		m_op_group_parse = true;

    		Expr();      

    		if (m_token != null) {
    			consumeExpected(')');    	 
    		}

    		m_op_group_parse = false;

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		matchFound = true;
    	}
    	else if ((m_token != null) && ((('.' == m_tokenChar) && (m_token.length() > 1) && Character.isDigit(m_token.charAt(1))) 
    			                                                                                             || Character.isDigit(m_tokenChar))) {          	
    		if (lookahead('[', 1)) {
    			// An XPath predicate follows a numeric literal

    			StringBuffer strBuff = new StringBuffer();
    			String str1 = m_token;    	     	 
    			String str2 = null;

    			nextToken();

    			strBuff.append('[');    	 
    			consumeExpected('[');

    			boolean isXPathExprOk = false;

    			while (m_token != null) {
    				strBuff.append(m_token + " ");
    				str2 = (strBuff.toString()).trim();

    				if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
    					isXPathExprOk = true;

    					consumeExpected(']');

    					str2 = str2.substring(1, str2.length() - 1);

    					break;
    				}

    				nextToken();
    			}

    			if (isXPathExprOk) {    		 
    				appendOp(2, OpCodes.XPath3OpCodes.OP_LITERAL_WITH_PREDICATE);

    				m_xpathLiteralWithPredicate = new XPathLiteralWithPredicate();
    				m_xpathLiteralWithPredicate.setLiteralStr(str1);
    				m_xpathLiteralWithPredicate.setPredicateStr(str2);
    			}
    		}
    		else {
    			appendOp(2, OpCodes.OP_NUMBERLIT);
    			
    			if (lookahead('e',1) || lookahead('E',1) || lookahead(';',1)) {    			   
    			   nextToken();
    			   
    			   error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ m_token });
    			}

    			Number(); 
    		}

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		matchFound = true;
    	}
    	else if (tokenIs(Keywords.FUNCTION) && lookahead('(', 1)) {
    		// XPath parse for inline function expression    	

    		appendOp(2, OpCodes.XPath3OpCodes.OP_INLINE_FUNCTION);

    		XPathInlineFunction xpathInlineFunc = xpathParseInlineFunctionExpr();

    		m_xpath_inlineFuncStack.push(xpathInlineFunc);

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		matchFound = true;

    	}
    	else if (((tokenIs(Keywords.NODETYPE_TEXT_STRING) || tokenIs(Keywords.NODETYPE_NODE_STRING) || tokenIs(Keywords.NODETYPE_COMMENT_STRING)) 
    			&& lookahead('(', 1) && lookahead(')', 2) && lookahead('[', 3))) {
    		// XPath parse for expression string like text()[..],
    		// text()[..]/abc, or node() pattern equivalents.

    		appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_BUILT_IN_NODE_KIND_EXPR);

    		m_xpathBuiltInNodeKindExpr = new XPathBuiltInNodeKindExpr();

    		String nodeStr = null;

    		if (tokenIs(Keywords.NODETYPE_TEXT_STRING)) {
    			nodeStr = "text()";
    			consumeExpected(Keywords.NODETYPE_TEXT_STRING);
    		}
    		else if (tokenIs(Keywords.NODETYPE_NODE_STRING)) {
    			nodeStr = "node()";
    			consumeExpected(Keywords.NODETYPE_NODE_STRING);
    		}
    		else if (tokenIs(Keywords.NODETYPE_COMMENT_STRING)) {
    			nodeStr = "comment()";
    			consumeExpected(Keywords.NODETYPE_COMMENT_STRING);
    		}

    		m_xpathBuiltInNodeKindExpr.setNodeStr(nodeStr);

    		consumeExpected('(');
    		consumeExpected(')');
    		consumeExpected('[');

    		StringBuffer strBuff = new StringBuffer();

    		while (m_token != null) {
    			if (!tokenIs(']')) {
    				strBuff.append(m_token + " ");
    				nextToken();
    			}
    			else {
    				break; 
    			}    	       	   
    		}

    		String xpathPredicateValStr = (strBuff.toString()).trim();

    		if (xpathPredicateValStr.length() > 0) {
    			m_xpathBuiltInNodeKindExpr.setXpathPredicateValStr(xpathPredicateValStr);
    		}

    		strBuff = new StringBuffer(); 

    		if (m_token != null) {
    			consumeExpected(']');

    			if (tokenIs('/')) {
    				consumeExpected('/');

    				while (m_token != null) {
    					strBuff.append(m_token + " ");
    					nextToken();  
    				}
    			}
    		}

    		String xpathSuffixValStr = (strBuff.toString()).trim();

    		if (xpathSuffixValStr.length() > 0) {
    			m_xpathBuiltInNodeKindExpr.setXpathSuffixValStr(xpathSuffixValStr);
    		}

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		matchFound = true;
    	}
    	else if (lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3)))
    	{    		    		    		
    		
    		StringBuffer strBuff = new StringBuffer();
    		String str1 = null;
    		String str2 = null;
    		
    		boolean isXPathExprOk = false;

    		while (m_token != null) {
    			strBuff.append(m_token + " ");
    			str1 = (strBuff.toString()).trim();

    			if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    				consumeExpected(')');

    				if (tokenIs('/') && !lookahead('/', 1)) {
    					consumeExpected('/');

    					if (lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))) {
    						strBuff = new StringBuffer();

    						while (m_token != null) {
    							strBuff.append(m_token + " ");
    							str2 = (strBuff.toString()).trim();

    							if (tokenIs(')') && lookahead(null, 1) && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    								consumeExpected(')');

    								isXPathExprOk = true;

    								break;
    							}

    							nextToken();
    						}

    						if (isXPathExprOk) {
    							break;  
    						}
    					}
    				}
    			}

    			nextToken();
    		}

    		if (isXPathExprOk && !str1.contains(Keywords.FUNC_RANDOM_NUMBER_GENERATOR + " (")) {
    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    			List<String> seqOrArrayXPathItems = new ArrayList<String>();

    			str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    			str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

    			seqOrArrayXPathItems.add("(" + str1 + ")");

    			m_xpathSequenceConstructor = new XPathSequenceConstructor();              
    			m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);
    			m_xpathSequenceConstructor.setXPathSuffixStr(str2);

    			matchFound = true;
    		}
    		else {
    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);

    			matchFound = FunctionCall();
    			
        		if ((Keywords.FUNC_RANDOM_NUMBER_GENERATOR).equals(m_xpath_func_name)) {
        			if (tokenIs(Keywords.Q_MARK)) {
        				// XPath parse for function call expression like, 
        				// fn:random-number-generator()?...

        				consumeExpected(Keywords.Q_MARK);

        				String funcSuffix = m_token;

        				if ((Keywords.NUMBER).equals(funcSuffix)) {
        					consumeExpected(Keywords.NUMBER);
        				}
        				else if ((Keywords.NEXT).equals(funcSuffix)) {
        					consumeExpected(Keywords.NEXT);

        					if (tokenIs('(')) {
        						consumeExpected('(');
        						consumeExpected(')');

        						funcSuffix += "()";

        						if (tokenIs(Keywords.Q_MARK)) {
        							consumeExpected(Keywords.Q_MARK);

        							funcSuffix += Keywords.Q_MARK;
        							funcSuffix += m_token;

        							if (tokenIs(Keywords.NUMBER)) {
        								consumeExpected(Keywords.NUMBER); 
        							}
        							else if (tokenIs(Keywords.PERMUTE)) {
        								funcSuffix = xpathParseRandomNumGeneratorPermute(funcSuffix);
        							}
        							else {
        								error(XPATHErrorResources.ER_UNEXPECTED_TOKEN, new Object[]{ m_token, Keywords.Q_MARK }); 
        							}        			           			   
        						}
        					}
        				}
        				else if ((Keywords.PERMUTE).equals(funcSuffix)) {
        					funcSuffix = xpathParseRandomNumGeneratorPermute(funcSuffix);        			
        				}

        				m_unary_lookup_list.add(funcSuffix);
        			}

        			m_xpath_func_name = null;
        			m_xpath_func_namespace = null;
        		}
        		else if (matchFound && tokenIs(Keywords.XPATH_SIMPLE_MAP_OP) && !lookahead('=', 1) 
        				                                                                        && lookahead('(', 2)
        				                                                                        && (prevTokenQueuePos.getQueueMark() == 1)) {
        			int qMark = m_queueMark;
        			
        			m_xpath_func_name = null;
        			m_xpath_func_namespace = null;
        			
        			Lexer.resetXPathOpMap(m_expression, m_ops);
        			
        			restoreTokenQueueXPathParsePos(prevTokenQueuePos);
        			
        			strBuff = new StringBuffer(); 
        			str1 = null;
        		    str2 = null;
        		    
        		    ObjectVector tokenQueue = m_ops.getTokenQueue();
        		    int size1 = tokenQueue.size();
        		    
        		    for (int idx = 0; idx < (qMark - 1); idx++) {
        		       Object obj1 = tokenQueue.elementAt(idx);
        		       String tokenStr = getStrValueFromTokenObj(obj1);
        		       
        		       strBuff.append(tokenStr + " ");
        		    }
        		    
        		    str1 = (strBuff.toString()).trim();
        		    
        		    strBuff = new StringBuffer();
        		    
        		    for (int idx = qMark; idx < size1; idx++) {
        		       Object obj1 = tokenQueue.elementAt(idx);
         		       String tokenStr = getStrValueFromTokenObj(obj1);
         		       
         		       strBuff.append(tokenStr + " ");
        		    }
        		    
        		    str2 = (strBuff.toString()).trim();
        		    
        		    str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
        		    str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
        		    
        		    insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SIMPLE_MAP);
        		    
        		    appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR); 

 				    XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
 				    xpathIdentityExpr.setXpathExprStr(str1);

 				    m_xpathIdentityExprList.add(xpathIdentityExpr);
 				    
 				    appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR); 

				    XPath3IdentityExpr xpathIdentityExpr2 = new XPath3IdentityExpr();        					         					         					 
				    xpathIdentityExpr2.setXpathExprStr(str2);

				    m_xpathIdentityExprList.add(xpathIdentityExpr2);
        		}
    		}                
    	}
    	else
    	{
    		matchFound = false;
    	}
    }

    return matchFound;
  }
  
  protected XPathInlineFunction xpathParseInlineFunctionExpr() throws javax.xml.transform.TransformerException {
      
	  XPathInlineFunction xpathInlineFunction = new XPathInlineFunction();
      
      List<XPathInlineFunctionParameter> funcParamList = new ArrayList<XPathInlineFunctionParameter>();      
      
      nextToken();
      
      consumeExpected('(');

      if (!tokenIs(')')) {
          while (!tokenIs(')') && m_token != null)
          {
              if (tokenIs(','))
              {
                  error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_PRECEDING_PARAM, null);
              }
    
              if (tokenIs('$'))
              {
                  nextToken();
                  
                  XPathInlineFunctionParameter inlineFunctionParameter = new XPathInlineFunctionParameter();                   
                  
                  if (lookahead(Keywords.AS, 1)) {
                     inlineFunctionParameter.setParamName(m_token);                     
                     
                     nextToken();
                     nextToken(); 
                     
                     XPathSequenceType paramType = new XPathSequenceType();
                     
                     XPathSequenceTypeExpr seqTypeExpr = xpathParseSequenceTypeExpr(true);
                     
                     paramType.setBuiltInSequenceType(seqTypeExpr.getBuiltInSequenceType());
                     paramType.setItemTypeOccurrenceIndicator(seqTypeExpr.getItemTypeOccurrenceIndicator());
                     paramType.setSequenceTypeKindTest(seqTypeExpr.getSequenceTypeKindTest());
                     paramType.setSequenceTypeFunctionTest(seqTypeExpr.getSequenceTypeFunctionTest());
                     paramType.setSequenceTypeMapTest(seqTypeExpr.getSequenceTypeMapTest());
                     paramType.setSequenceTypeArrayTest(seqTypeExpr.getSequenceTypeArrayTest());
                     inlineFunctionParameter.setParamType(paramType);                     
                  }
                  else {
                     inlineFunctionParameter.setParamName(m_token);
                     nextToken();
                  }
                  
                  funcParamList.add(inlineFunctionParameter);
              }
    
              if (!tokenIs(')'))
              {
                  consumeExpected(',');
    
                  if (tokenIs(')'))
                  {
                      error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_FOLLOWING_PARAM, null);                    
                  }
              }
          }    
      }
      
      xpathInlineFunction.setFuncParamList(funcParamList);
      
      consumeExpected(')');
      
      if (tokenIs(Keywords.AS)) {
         nextToken();
         
         XPathSequenceTypeExpr seqTypeExpr = xpathParseSequenceTypeExpr(true);
         
         XPathSequenceType returnType = new XPathSequenceType();
         
         returnType.setBuiltInSequenceType(seqTypeExpr.getBuiltInSequenceType());
         returnType.setItemTypeOccurrenceIndicator(seqTypeExpr.getItemTypeOccurrenceIndicator());
         returnType.setSequenceTypeKindTest(seqTypeExpr.getSequenceTypeKindTest());
         returnType.setSequenceTypeFunctionTest(seqTypeExpr.getSequenceTypeFunctionTest());
         returnType.setSequenceTypeMapTest(seqTypeExpr.getSequenceTypeMapTest());
         returnType.setSequenceTypeArrayTest(seqTypeExpr.getSequenceTypeArrayTest());                  
         
         xpathInlineFunction.setReturnType(returnType);
      }
      
      consumeExpected('{');
      
      /**
       * While parsing the XPath expression string that forms body of inline
       * function expression, we only get this XPath expression's string value,
       * as determined below and store that within an object of class
       * 'XPathInlineFunction'.
       */
      
      StringBuffer strBuff = new StringBuffer();      
      String str1 = null;
      
      strBuff.append("{");
      
      boolean isXPathExprOk = false;  
      
      while (m_token != null) {
    	 strBuff.append(m_token + " ");
    	 str1 = (strBuff.toString()).trim();
    	 
    	 if (tokenIs('}') && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) {
    		isXPathExprOk = true;
    		
    		str1 = (str1.substring(1, str1.length() - 1)).trim();
    		    		
    		str1 = str1.replace(": =", ":=");
    		
    		int idx = str1.indexOf(" : ");
    		
    		if (idx != -1) {
    		   // Checking, whether substring " : " is within 
			   // string literal.
    			
    		   String prefixStr = str1.substring(0, idx);
    		   String suffixStr = str1.substring(idx + 3);
    		   
    		   if (!(prefixStr.contains("'") && suffixStr.contains("'"))) {
    			  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    		   }
    		}
    		
    		if ("".equals(str1)) {
    		   str1 = "()";
    		}
    		
    		consumeExpected('}');
    		 
    		break;
    	 }
    	 
    	 nextToken();
      }
      
      if (isXPathExprOk) {
    	  xpathInlineFunction.setFuncBodyXPathExprStr(str1);
    	  
    	  if (tokenIs('[')) {    		  
    		 strBuff = new StringBuffer();
    		 str1 = null;
    		 
    		 consumeExpected('[');    		     		     		     		 
    		 strBuff.append('[');
    		 
    		 boolean isXPathPredicateOk = false;
    		 
    		 while (m_token != null) {
    			 strBuff.append(m_token + " ");
    			 str1 = (strBuff.toString()).trim();

    			 if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')) {
    				 isXPathPredicateOk = true;
    				 
    				 str1 = (str1.substring(1, str1.length() - 1)).trim();    				 
    				 consumeExpected(']');

    				 break;
    			 }

    			 nextToken();
    		 }
    		 
    		 if (isXPathPredicateOk) {
    			 xpathInlineFunction.setXpathExprPredicateStr(str1);    			 
    		 }
    		 else {
    			 error(XPATHErrorResources.ER_XPATH_INLINE_FUNCTION2, new Object[]{}); 
    		 }
    	  }
    	  
    	  if (tokenIs('(')) {
    		 strBuff = new StringBuffer();
     		 str1 = null;
     		 
     		 consumeExpected('(');    		     		     		     		 
     		 strBuff.append('(');
     		 
     		 boolean isFuncArgStrOk = false;
     		 
     		 while (m_token != null) {
     			strBuff.append(m_token + " ");
     			str1 = (strBuff.toString()).trim();
     			
     			if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
     			   isFuncArgStrOk = true;
     			   
     			   str1 = (str1.substring(1, str1.length() - 1)).trim();
     			   str1 = "(" + str1 + ")"; 
     			  
     			   consumeExpected(')');
     			   
     			   break;
     			}
     			
     			nextToken();
     		 }
     		 
     		 if (isFuncArgStrOk) {
   			    xpathInlineFunction.setFuncArgString(str1);    			 
   		     }
   		     else {
   		    	error(XPATHErrorResources.ER_XPATH_INLINE_FUNCTION3, new Object[]{}); 
   		     }     		 
    	  }
      }      
      else {        
    	  error(XPATHErrorResources.ER_XPATH_INLINE_FUNCTION, new Object[]{});
      }
      
      return xpathInlineFunction;
  }

  /**
   * Method definition, to do an XPath parse for 
   * a function argument.
   *
   * Argument    ::=    Expr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Argument() throws javax.xml.transform.TransformerException
  {
	
    m_isFunctionArgumentParse = true;
    
	int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    
	if (!(tokenIs(Keywords.ARRAY) && lookahead('{', 1))) {
       appendOp(2, OpCodes.OP_ARGUMENT);
	}
    
    if (tokenIs(Keywords.MINUS) && lookahead('(', 1)) {       
    	appendOp(2, OpCodes.OP_NEG);

    	nextToken();
    }
    else if ((m_tokenChar == '+') && lookahead('(', 1)) {       
    	appendOp(2, OpCodes.XPath3OpCodes.OP_POS);

    	nextToken();
    }
    
    if (tokenIs('(')) {
    	// XPath literal sequence as, function argument
    	
    	TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    	
    	if (lookahead(')', 1)) {
	        // An XPath function argument is () (i.e, an empty sequence),
    		// possibly followed by XPath expression valid suffix.
    		
	        xpathParseArgumentEmptySequence(opPos);
	        
	        m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                        m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
 
            m_isFunctionArgumentParse = false;

	        return;
    	}
    	else if (lookahead('(', 1) && lookahead(')', 2)) {
    		consumeExpected('(');
    		consumeExpected('(');
    		consumeExpected(')');                                		
    		
    		StringBuffer strBuff = new StringBuffer();
    		String str1 = null;
    		
    		strBuff.append('(' + " ");
    		strBuff.append(')' + " ");
    		
    		boolean isXPathExprOk = false;
    		
    		if (tokenIs('=')) {    			
    			strBuff.append('=' + " ");    		       		   
    			consumeExpected('=');

    			while (m_token != null) {
    				strBuff.append(m_token + " ");
    				str1 = (strBuff.toString()).trim();

    				if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) 
    						                                 && StringUtil.isStrHasBalancedParentheses(str1.substring(0, str1.length() - 1), '(', ')')) {
    					str1 = (str1.substring(0, str1.length() - 1)).trim();

    					isXPathExprOk = true;

    					consumeExpected(')');

    					break;
    				}

    				nextToken();
    			}
    		}
    		
    		if (isXPathExprOk) {
    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    			List<String> seqConstructorXPathParts = new ArrayList<String>();
    			seqConstructorXPathParts.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

    			List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
    			XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    			xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	

    			seqConsList.add(xPathSeqConstructor);

    			List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    			funcArgUsedSeq.add(Boolean.valueOf(false));
    			
    			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    			m_isFunctionArgumentParse = false;

    			return;
    		}
    		else {
    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		}    		
    	}
    	    	
    	boolean isFnArgResolved = false;
    	
    	StringBuffer strBuff2 = new StringBuffer();
    	
    	String str2 = null;
    	String str3 = null;
    	
    	String xpathOpStr = null;
    	String str4 = null;
    	   	
    	while (m_token != null) {
    		strBuff2.append(m_token + " ");
    		str2 = (strBuff2.toString()).trim(); 

    		if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')') && 
    				                                                                  !(lookahead(Keywords.OR, 1) || lookahead(Keywords.AND, 1)
    				                                                                		               || lookahead(Keywords.UNION, 1)
    				                                                                		               || lookahead('|', 1)
    				                                                                		               || lookahead(Keywords.STR_CONCAT, 1)
    				                                                                		               || lookahead(Keywords.INTERSECT, 1)
    				                                                                		               || lookahead(Keywords.EXCEPT, 1))) {    			
    			consumeExpected(')');
    			
    			boolean isXPathPredicateSuffix = false;
    			
    			if (tokenIs('[')) {
    			   isXPathPredicateSuffix = true;
    			}
    			else if (tokenIs('!') && lookahead('=', 1)) {
    			   xpathOpStr = "!=";    			       			   
    			   consumeExpected('!');
    			}
    			else if (tokenIs('<') && lookahead('=', 1)) {
     			   xpathOpStr = "<=";     			   
     			   consumeExpected('<');
     			}
    			else if (tokenIs('>') && lookahead('=', 1)) {
      			   xpathOpStr = ">=";      			   
      			   consumeExpected('>');
      			}
    			else if (tokenIs('<') && lookahead('<', 1)) {
      			   xpathOpStr = "<<";     			   
      			   consumeExpected('<');
      			}
    			else if (tokenIs('>') && lookahead('>', 1)) {
       			   xpathOpStr = ">>";     			   
       			   consumeExpected('>');
       			}
    			
    			if (!isXPathPredicateSuffix && (xpathOpStr == null) && (tokenIs(')') || tokenIs(','))) {
    				str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    				
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

        			List<String> seqConstructorXPathParts = new ArrayList<String>();
        			seqConstructorXPathParts.add(str2);

        			List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
        			XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
        			xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	

        			seqConsList.add(xPathSeqConstructor);

        			List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
        			funcArgUsedSeq.add(Boolean.valueOf(false));
        			
        			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
        					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

        			m_isFunctionArgumentParse = false;

        			return;
    			}
    			
    			if (isXPathPredicateSuffix) {
    			   isXPathPredicateSuffix = false;
    				
    			   while (m_token != null) {
    				  strBuff2.append(m_token + " ");
    		    	  str2 = (strBuff2.toString()).trim();
    		    	  
    		    	  if (tokenIs(']') && (lookahead(')', 1) || lookahead(',', 1)) 
    		    			           && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')
    		    			           && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
    		    		  consumeExpected(']');
    		    		  
    		    		  isXPathPredicateSuffix = true;
    		    		  
    		    		  break;
    		    	  }
    		    	  
    		    	  nextToken();
    			   }
    			   
    			   if (isXPathPredicateSuffix) {    				     				  
    				   appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    				   str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);  

    				   XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    				   xpathIdentityExpr.setXpathExprStr(str2);

    				   m_xpathIdentityExprList.add(xpathIdentityExpr);

    				   List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    				   funcArgUsedSeq.add(Boolean.valueOf(false));

    				   m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    						                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    				   m_isFunctionArgumentParse = false;

    				   return;
    			   }
    			}
    			
    			if (tokenIs(Keywords.PLUS) || tokenIs(Keywords.MINUS) || tokenIs(Keywords.MULT) || tokenIs(Keywords.DIV) || tokenIs(Keywords.MOD) || tokenIs(Keywords.IDIV)
    					                         || tokenIs('=') || tokenIs('<') || tokenIs('>') || tokenIs(Keywords.VC_EQ) || tokenIs(Keywords.VC_NE) 
    					                         || tokenIs(Keywords.VC_LT) || tokenIs(Keywords.VC_LE) || tokenIs(Keywords.VC_GT) || tokenIs(Keywords.VC_GE)) {
    			   if (xpathOpStr == null) {
    			      xpathOpStr = m_token;
    			   }                   
    			   
    			   nextToken();
    			   
    			   strBuff2 = new StringBuffer();
    				
    			   while (m_token != null) {
    				   strBuff2.append(m_token + " ");
    				   str3 = (strBuff2.toString()).trim();
        			   
        			   if (tokenIs(')') && lookahead(')', 1) && StringUtil.isStrHasBalancedParentheses(str3, '(', ')')) {
        				   consumeExpected(')');
        				   
        				   isFnArgResolved = true;
        				   
        				   break;
        			   }
        			   else if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses((str3.substring(0, str3.length() - 1)).trim(), '(', ')')) {
                           isFnArgResolved = true;
    					   
    					   str3 = (str3.substring(0, str3.length() - 1)).trim();

    					   break;  
        			   }
        			   else if (tokenIs(',') && StringUtil.isStrHasBalancedParentheses((str3.substring(0, str3.length() - 1)).trim(), '(', ')')) {
    					   isFnArgResolved = true;
    					   
    					   str3 = (str3.substring(0, str3.length() - 1)).trim();

    					   break;
    				   }

    				   nextToken();
    			   }
    			}
    			
    			if (isFnArgResolved) {
    			   break;	
    			}
    			
    			if (tokenIs(')') || tokenIs(',')) {
    			   isFnArgResolved = true;
    			   
    			   break;
    			}
    			else if (tokenIs('[')) {
    			   strBuff2 = new StringBuffer();
    			       			   
    			   while (m_token != null) {
    				  strBuff2.append(m_token + " ");
    				  str3 = (strBuff2.toString()).trim(); 
    				  
    				  if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str3, '[', ']')) {
    					 consumeExpected(']');
    					 
    					 if ((tokenIs(')') || tokenIs(','))) {
    					    isFnArgResolved = true;    					 
    					 
    					    str3 = (str3.substring(1, str3.length() - 1)).trim();
    					 }
    					 
    					 break;
    				  }
    				   
    				  nextToken();
    			   }
    			   
    			   if (isFnArgResolved) {
    				  break;  
    			   }
    			}
    			else if (tokenIs(Keywords.XPATH_SIMPLE_MAP_OP)) {    			       			   
    			   consumeExpected(Keywords.XPATH_SIMPLE_MAP_OP);
    			   
    			   xpathOpStr = Keywords.XPATH_SIMPLE_MAP_OP;
    			   
    			   strBuff2 = new StringBuffer();
    			   
    			   while (m_token != null) {
    				  strBuff2.append(m_token + " ");
    				  str4 = (strBuff2.toString()).trim();
    				      				      				  
    				  if ((tokenIs(')') || tokenIs(',')) && StringUtil.isStrHasBalancedParentheses((str4.substring(0, str4.length() - 1)).trim(), '(', ')')) {
    					 isFnArgResolved = true;
    					 
    					 str4 = (str4.substring(0, str4.length() - 1)).trim();
     					 
     					 break; 
    				  }
    				  
    				  nextToken();
    			   }
    			   
    			   if (isFnArgResolved) {
     				  break;  
     			   }
    			}
    		}

    		nextToken();
    	}
    	
    	if (isFnArgResolved && (Keywords.PLUS).equals(xpathOpStr) || (Keywords.MINUS).equals(xpathOpStr) || (Keywords.NODETYPE_ANYELEMENT_STRING).equals(xpathOpStr) 
    			                                                                || (Keywords.DIV).equals(xpathOpStr) || (Keywords.MOD).equals(xpathOpStr) 
    			                                                                || (Keywords.IDIV).equals(xpathOpStr) || "=".equals(xpathOpStr) || "!=".equals(xpathOpStr)
    			                                                                || "<=".equals(xpathOpStr) || ">=".equals(xpathOpStr)
    			                                                                || (Keywords.VC_EQ).equals(xpathOpStr) || (Keywords.VC_NE).equals(xpathOpStr) || (Keywords.VC_LT).equals(xpathOpStr)
    			                                                                || (Keywords.VC_LE).equals(xpathOpStr) || (Keywords.VC_GT).equals(xpathOpStr) || (Keywords.VC_GE).equals(xpathOpStr)
    			                                                                || "<<".equals(xpathOpStr) || ">>".equals(xpathOpStr)) {
    		insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		List<String> seqConstructorXPathParts = new ArrayList<String>();

    		str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

    		seqConstructorXPathParts.add(str2);

    		List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();

    		XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 

    		xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);

    		seqConsList.add(xPathSeqConstructor);    		
    		
    		if (str3 != null) {    		   
    			if ((Keywords.PLUS).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_PLUS);
    			}
    			else if ((Keywords.MINUS).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_MINUS);
    			}
    			else if ((Keywords.NODETYPE_ANYELEMENT_STRING).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_MULT);
    			}
    			else if ((Keywords.DIV).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_DIV);
    			}
    			else if ((Keywords.MOD).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_MOD);
    			}
    			else if ((Keywords.IDIV).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_IDIV);
    			}
    			else if ("=".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_EQUALS);
    			}
    			else if ("!=".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_NOTEQUALS);
    			}
    			else if ("<".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_LT);
    			}
    			else if ("<=".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_LTE);
    			}
    			else if (">".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_GT);
    			}
    			else if (">=".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.OP_GTE);
    			}
    			else if ((Keywords.VC_EQ).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_EQUALS);
    			}
    			else if ((Keywords.VC_NE).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_NOT_EQUALS);
    			}
    			else if ((Keywords.VC_LT).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LT);
    			}
    			else if ((Keywords.VC_LE).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_LE);
    			}
    			else if ((Keywords.VC_GT).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GT);
    			}
    			else if ((Keywords.VC_GE).equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_VC_GE);
    			}
    			else if ("<<".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_PRECEDE);
    			}
    			else if (">>".equals(xpathOpStr)) {
    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NC_FOLLOWS);
    			}

    			appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    			str3 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str3); 

    			XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
				xpathIdentityExpr.setXpathExprStr(str3);
				 
				m_xpathIdentityExprList.add(xpathIdentityExpr);
    		}
    		
    		List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    		funcArgUsedSeq.add(Boolean.valueOf(false));

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		m_isFunctionArgumentParse = false;

    		return;
    	}    	    	
    	else if (isFnArgResolved && (str2.contains(",") || (str3 != null) || (xpathOpStr != null))) {
    		insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		List<String> seqConstructorXPathParts = new ArrayList<String>();
    		
    		str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 
    		
    		str2 = (str2.substring(1, str2.length() - 1)).trim();
    		
    		if (!(str2.startsWith(Keywords.FOR) || str2.startsWith(Keywords.LET) || 
    				                               str2.startsWith(Keywords.SOME) || 
    				                               str2.startsWith(Keywords.EVERY) || 
    				                               str2.startsWith(Keywords.IF))) {
    			if (str2.startsWith("(") && !str2.endsWith(")") && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    				str2 = "(" + str2 + ")";
    			}
    			else if (!str2.startsWith("(") && str2.endsWith(")") && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    				str2 = "(" + str2 + ")";
    			}
    		}
    		
    		if (str3 != null) {
    		   str3 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str3);
    		}
    		
    		if (str4 != null) {
     		   str4 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str4);
     		}
    		
    		seqConstructorXPathParts.add(str2);

    		List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
    		
    		XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    		
    		xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);
    		xPathSeqConstructor.setXPathPredicateExpr(str3);
    		xPathSeqConstructor.setXPathSuffixStr(str4);
    		
    		xPathSeqConstructor.setXPathOp(xpathOpStr);

    		seqConsList.add(xPathSeqConstructor);

    		List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    		funcArgUsedSeq.add(Boolean.valueOf(false));

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		m_isFunctionArgumentParse = false;
    		
    		return;
    	}
    	else if (isFnArgResolved && (xpathOpStr == null) && (str3 == null) && (str4 == null)) {    		
    		appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    		str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2); 

    		XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    		xpathIdentityExpr.setXpathExprStr(str2);

    		m_xpathIdentityExprList.add(xpathIdentityExpr);

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		m_isFunctionArgumentParse = false;

    		return;
    	}
    	else { 
    	   restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		
    	   TokenQueuePosition prevTokenQueuePos1 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    		
    	   StringBuffer strBuff_1 = new StringBuffer();
    	   StringBuffer strBuff_2 = new StringBuffer();
    	   
    	   String str_1 = null;
    	   String str_2 = null;
    	   
    	   String xpathOpNameStr = null;
    	   
    	   boolean isXpathExprOk = false;
    	   
    	   while (m_token != null) {
    		  if (tokenIs('=')) {
    			 xpathOpNameStr = m_token;
    			 
    			 consumeExpected('=');
    		  }
    		  
    		  if (xpathOpNameStr == null) {
    			 strBuff_1.append(m_token + " ");
    			 str_1 = (strBuff_1.toString()).trim(); 
    		  }
    		  else {
    			 strBuff_2.append(m_token + " ");
    			 str_2 = (strBuff_2.toString()).trim();
    		  }
    		      		  
    		  if (tokenIs(')') && (xpathOpNameStr != null)) {
    			 if ((str_1 != null) && (str_2 != null)) {
    				 if ((str_1 != null) && (str_2 != null)) {
    					 if (str_1.startsWith("(") && str_1.endsWith(")") && str_2.startsWith("(") && str_2.endsWith(")")) {
    						 if (StringUtil.isStrHasBalancedParentheses(str_1, '(', ')') && 
    								                                                        StringUtil.isStrHasBalancedParentheses(str_2, '(', ')')) {
    							 isXpathExprOk = true;
    							 
    							 consumeExpected(')');

    							 break;
    						 }
    					 }
    				 } 
     			 } 
    		  }
    		  else if (tokenIs(',') && (xpathOpNameStr != null)) {
     			 if ((str_1 != null) && (str_2 != null)) {
     				if (str_1.startsWith("(") && str_1.endsWith(")") && str_2.startsWith("(") && str_2.endsWith(")")) {
     				   if (StringUtil.isStrHasBalancedParentheses(str_1, '(', ')') && 
     						                                                          StringUtil.isStrHasBalancedParentheses(str_2, '(', ')')) {
     					   isXpathExprOk = true;
     					   
     					   consumeExpected(',');
     					   
     					   break;
     				   }
     				}
     			 }
     		  }
    		  
    		  nextToken();
    	   }
    	   
    	   if (isXpathExprOk) {    		   
    		   m_xpath_op_lstr = str_1;
   			   m_xpath_op_rstr = str_2;
   			
   			   m_xpath_op_name_str = Keywords.EQUAL;
   	           
   	           appendOp(2, OpCodes.OP_EQUALS);
   	           
	           m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                           m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

               m_isFunctionArgumentParse = false;

               return;
    	   }
    	   else {
    		   restoreTokenQueueXPathParsePos(prevTokenQueuePos1); 
    	   }
    	       		
	       consumeExpected('(');
	       
	       boolean isForLetClause = false;
	       
	       if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET)) {
	    	   isForLetClause = true; 
	       }

	       boolean isQuantifiedExprClause = false;
	       
	       if (tokenIs(Keywords.SOME) || tokenIs(Keywords.EVERY)) {
	    	   isQuantifiedExprClause = true; 
	       }

	       boolean isIfExprClause = false;
	       
	       if (tokenIs(Keywords.IF)) {
	    	   isIfExprClause = true; 
	       }
	       	       
	       if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET) || tokenIs(Keywords.SOME) || tokenIs(Keywords.EVERY) || tokenIs(Keywords.IF)) {
	    	  boolean xpathCompositeExpr = false;
	    	   
	    	  StringBuffer strBuff1 = new StringBuffer();
	    	  
	    	  strBuff1.append("(" + m_token + " ");
	    	  
	    	  nextToken();
	    	  
	    	  String xpathExprStr = null;
	    	  
	    	  while (m_token != null) {
	    		 strBuff1.append(m_token + " ");
	    		 xpathExprStr = (strBuff1.toString()).trim();
	    		 
	    		 if (tokenIs(')') && ((isForLetClause && xpathExprStr.contains(Keywords.RETURN)) || 
	    				              (isQuantifiedExprClause && xpathExprStr.contains(Keywords.SATISFIES)) || 
	    				              (isIfExprClause && xpathExprStr.contains(Keywords.ELSE))) 
	    				                                                              && StringUtil.isStrHasBalancedParentheses(xpathExprStr, '(', ')')) {
	    			xpathCompositeExpr = true;
	    			
	    			int size1 = xpathExprStr.length();
	    			xpathExprStr = xpathExprStr.substring(1, size1 - 1);
	    			xpathExprStr = xpathExprStr.trim();
	    			
	    			xpathExprStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(xpathExprStr);
	    			
	    			break; 
	    		 }
	    		 
	    		 nextToken();
	    	  }
	    	  
	    	  if (xpathCompositeExpr) {		    	  
	    		  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
	    		  
	    		  List<String> seqConstructorXPathParts = new ArrayList<String>();
	    		  seqConstructorXPathParts.add(xpathExprStr);
	    		  
	    		  List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
	    		  XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
	    		  xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	
	    		  
	    		  seqConsList.add(xPathSeqConstructor);
	    		  
	    		  List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
	    		  funcArgUsedSeq.add(Boolean.valueOf(false));

	    		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
	    				                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

	    		  m_isFunctionArgumentParse = false;
	    		  
	    		  if (lookahead(',', 1)) {
	    			 consumeExpected(')'); 
	    		  }

	    		  return;	              	              
		      }
	    	  else {
	    		  error(XPATHErrorResources.ER_FOR_EXPR_6, new Object[]{});
	    	  }
	       }	       
	       		
	       List<String> seqConstructorXPathParts = new ArrayList<String>();
	       
	       prevTokenQueuePos1 = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
	       
	       xpathParseSequenceOrArrayLiteralConstructor(seqConstructorXPathParts, '(', ')');
	       
	       boolean isXPathExprOk = false;	       
	       String xpathExprStr = null;	       
	       
	       if (seqConstructorXPathParts.size() == 1) {
	    	  String str1 = seqConstructorXPathParts.get(0);	    	  
	    	  
	    	  if (!StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
	    		 restoreTokenQueueXPathParsePos(prevTokenQueuePos1);
	    		 
	    		 StringBuffer strBuff = new StringBuffer();	
	    		 
	    		 strBuff.append("(");	    		
	    			    		 
	    		 while (m_token != null) {
	    			strBuff.append(m_token + " ");
	    			xpathExprStr = (strBuff.toString()).trim(); 
	    			
	    			if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) && 
	    					                                                    StringUtil.isStrHasBalancedParentheses(xpathExprStr, '(', ')')) {
	    				isXPathExprOk = true;
	    				
	    				break;
	    			}
	    			
	    			nextToken();
	    		 }
	    	  }
	       }
	       
	       if (isXPathExprOk) {	    	   
	    	   boolean isEmptySeq = isXPathExprStrEmptySeq(xpathExprStr);
	    	   
	    	   if (!isEmptySeq) {
	    		   // Whitespace normalization within substring like, (( & )).
	    		   
	    		   xpathExprStr = xpathExprStr.replaceAll("\\(\\s+\\(", "((");
	    		   xpathExprStr = xpathExprStr.replaceAll("\\)\\s+\\)", "))");

	    		   if (xpathExprStr.startsWith("(") && xpathExprStr.endsWith(")")) {	    			   
	    			   xpathExprStr = xpathExprStr.substring(1, xpathExprStr.length() - 1);

	    			   xpathExprStr = xpathExprStr.trim();	    	
	    		   }

	    		   xpathExprStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(xpathExprStr);
	    	   }
	    	   else {
	    		   xpathExprStr = "()"; 
	    	   }

	    	   insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

	    	   List<String> seqConstructorXPathParts2 = new ArrayList<String>();
	    	   seqConstructorXPathParts2.add(xpathExprStr);

	    	   List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
	    	   XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
	    	   xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts2);    	
	    	   
	    	   seqConsList.add(xPathSeqConstructor);
	    	   
	    	   List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
	    	   funcArgUsedSeq.add(Boolean.valueOf(false));

	    	   m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
	    			                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

	    	   m_isFunctionArgumentParse = false;

	    	   return;
	       }
	       else {
	    	   restoreTokenQueueXPathParsePos(prevTokenQueuePos1);
	    	   
	    	   seqConstructorXPathParts = new ArrayList<String>();
	    	   
	    	   xpathParseSequenceOrArrayLiteralConstructor(seqConstructorXPathParts, '(', ')');	    	   
	       }
	       
	       if (tokenIs(')') && !lookahead(null, 1)) {
	          consumeExpected(')');
	       }
	       else {	    	  
	    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
	    	  
	    	  StringBuffer strBuff = new StringBuffer();
	    	  
	    	  while (!lookahead(null, 1)) {
	    	     strBuff.append(m_token + " ");
	    	     
	    	     nextToken();
	    	  }	
	    	  
	    	  String str1 = strBuff.toString();
	    	  
	    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
	    	  
	    	  String[] strArr1 = str1.split("\\[.*\\]");
	    	  String[] strArr2 = str1.split("cast | castable | instance | treat");
	    	  
	    	  if ((strArr1.length == 2) && (strArr2.length == 2)) {	    	  
	    		  m_sequenceIndexExpr = new XPathSequenceIndexExpr();
	    		  m_sequenceIndexExpr.setXPathCompleteStr(str1);	    	  	    	  

	    		  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQ_INDEX_BINARY_EXPR);
	    	  }
	    	  else {
	    		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
	    		  
	    		  Expr();
	    	  }
	    	  
	    	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
                                                          m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
	    	  m_isFunctionArgumentParse = false;

	          return;
	       }
	       
	       boolean isSeqConstructorOk = true;
	       
	       if (seqConstructorXPathParts.size() > 1) {
	    	  int size1 = seqConstructorXPathParts.size();
	    	  
	    	  for (int idx = 0; idx < size1; idx++) {
	    		 String xPathStr = seqConstructorXPathParts.get(idx);
	    		 
	    		 if (!(StringUtil.isStrHasBalancedParentheses(xPathStr, '(', ')') && 
	    				                                                         StringUtil.isStrHasBalancedParentheses(xPathStr, '[', ']'))) {
	    			 isSeqConstructorOk = false;
	    			 
	    			 break;
	    		 }
	    	  }
	       }
	         
	       if ((seqConstructorXPathParts.size() > 1) && isSeqConstructorOk) {
	          insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
	          
	          List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
	          XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
	          xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	
	          
	          seqConsList.add(xPathSeqConstructor);
	      	  
	          List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
	      	  funcArgUsedSeq.add(Boolean.valueOf(false));	      		          
	       }
	       else {
	    	  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
	    	  
	    	  boolean isXPathParseOk = true;
	    	  
	    	  // Make a copy of token queue, to restore in 
	    	  // case of XPath parse exception.

	    	  ObjectVector tokenQueue = m_ops.m_tokenQueue;
	    	  int size1 = tokenQueue.size();
	    	  
	    	  List tokenList = new ArrayList();
	    	  
	    	  for (int idx = 0; idx < size1; idx++) {
	    		 Object tokenObj = tokenQueue.elementAt(idx);	    		 
	    		 tokenList.add(tokenObj);
	    	  }
	    	  
	    	  try {
	             Expr();
	    	  }
	    	  catch (TransformerException ex) {
	    		 isXPathParseOk = false;
	    		 
	    		 // Restore the token queue, to its original
	    		 // information.
	    		 
	    		 for (int idx = 0; idx < size1; idx++) {
	    			Object tokenObj = tokenList.get(idx);	    			
	    			tokenQueue.setElementAt(tokenObj, idx);
	    		 }
	    	  }
	    	  
	    	  if (!isXPathParseOk) {
	    		 restoreTokenQueueXPathParsePos(prevTokenQueuePos);
	    		 
	    		 String errTokenStr = m_token;
	    		 
	    		 StringBuffer strBuff = new StringBuffer();
	    		 String str1 = null;	    		 
	    		 
	    		 while (m_token != null) {
	    			strBuff.append(m_token + " ");
	    			str1 = (strBuff.toString()).trim();
	    			
	    			if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
	    			   isXPathParseOk = true;
	    			   
	    			   consumeExpected(')');
	    			   
	    			   break;
	    			}	    			
	    			
	    			nextToken();
	    		 }
	    		 
	    		 if (isXPathParseOk) {
	    			 insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);
	    			 
	    			 str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
	    			 
	    			 seqConstructorXPathParts = new ArrayList<String>();
	    			 seqConstructorXPathParts.add(str1);

	    			 List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
	    			 XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
	    			 xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	
	    			 
	    			 seqConsList.add(xPathSeqConstructor);
	    			 
	    			 List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
	    			 funcArgUsedSeq.add(Boolean.valueOf(false)); 
	    		 }
	    		 else {
	    			 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ errTokenStr });
	    		 }
	    	  }
	       }
	       
	       m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
           m_isFunctionArgumentParse = false;

           return;
    	}
    }
    else if (tokenIs(Keywords.MAP)) {
    	// XPath literal map expression as, function argument 
    	
    	mapFuncArg();
    	
    	m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

        m_isFunctionArgumentParse = false;

        return;
    }
    else if (tokenIs('[')) {
    	// XPath literal square array as, function argument
    	
    	consumeExpected('[');    		

    	List<String> arrConstructorXPathParts = new ArrayList<String>();
    	
    	StringBuffer strBuff = new StringBuffer();
    	
    	if (tokenIs(']')) {
    	   arrConstructorXPathParts.add("[]");    		
    	   consumeExpected(']');
    	}
    	
    	boolean isXPathPredicateOk = false;
    	
    	if (arrConstructorXPathParts.size() == 0) {    		
    		while (!tokenIs(')') && (m_token != null)) {    		
    			strBuff.append(m_token + " ");    	       	       	       	       	   
    			String str1 = (strBuff.toString()).trim();    	       	   

    			if (tokenIs('[')) {
    				boolean funcArgParseComplete = false; 

    				while (m_token != null) {
    					nextToken();
    					strBuff.append(m_token + " ");
    					str1 = (strBuff.toString()).trim();
    					
    					if (tokenIs(']') && (StringUtil.isStrHasBalancedParentheses(str1, '[', ']'))) {
    						arrConstructorXPathParts.add(str1);    		  
    						strBuff = new StringBuffer();

    						consumeExpected(']');

    						if (!tokenIs(',')) {
    							funcArgParseComplete = true;
    						}

    						break;
    					}
    				}

    				if (funcArgParseComplete) {
    					break; 
    				}
    			}
    			else if (tokenIs('(')) {
    				strBuff = new StringBuffer();

    				while (m_token != null) {
    					strBuff.append(m_token + " ");
    					str1 = (strBuff.toString()).trim();
    					
    					if (tokenIs(')') && !lookahead('[', 1) && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    						arrConstructorXPathParts.add(str1);    		  
    						strBuff = new StringBuffer();   				   

    						break;
    					}
    					else if (tokenIs('[')) {
    						nextToken();    						    						
    						
    						while (m_token != null) {
    							strBuff.append(m_token + " ");
    							str1 = (strBuff.toString()).trim();

    							if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')) {
    								arrConstructorXPathParts.add(str1);    		  
    								strBuff = new StringBuffer();
    								
    								isXPathPredicateOk = true;
    								
    								consumeExpected(']');

    								break;
    							}

    							nextToken();
    						}
    						
    						if (isXPathPredicateOk) {
    						   break;	
    						}
    					}

    					nextToken();
    				}
    			}
    			else if (tokenIs(',') && (StringUtil.isStrHasBalancedParentheses(str1, '(', ')') && 
    					                  StringUtil.isStrHasBalancedParentheses(str1, '[', ']'))) {
    				str1 = (str1.substring(0, str1.length() - 1)).trim();

    				if (!"".equals(str1)) {
    					arrConstructorXPathParts.add(str1);    		  
    				}
    				
    				strBuff = new StringBuffer();
    			}
    			else if (lookahead(']', 1)) {
    				arrConstructorXPathParts.add(str1);    		  
    				strBuff = new StringBuffer();

    				nextToken();

    				break;
    			}
    			else {
    				strBuff = new StringBuffer();
    				
    				boolean isEndOfFuncArg = false;
    				
    				while (m_token != null) {
    					strBuff.append(m_token + " ");
    					String str2 = (strBuff.toString()).trim();
    					
    					if ((tokenIs(',') && StringUtil.isStrHasBalancedParentheses(trimTrailingChar(str2),'(', ')')) || 
                                                     														(tokenIs(']') && StringUtil.isStrHasBalancedParentheses(trimTrailingChar(str2),'[', ']'))) {
    						str2 = (str2.substring(0, str2.length() - 1)).trim();
    						arrConstructorXPathParts.add(str2);
    						
    						if (tokenIs(']')) {
     						   isEndOfFuncArg = true;	
     						}

    						strBuff = new StringBuffer();    						
    						
    						break;
    					}
    					
    					nextToken();
    				}
    				
    				if (isEndOfFuncArg) {
    				   break;	
    				}
    			}
    			
    			if (isXPathPredicateOk) {
    			   break;	
    			}

    			nextToken();
    		}
    		
    		consumeExpected(']');
        } 
    	
    	// Normalize XPath expression list by removing,
    	// XPath empty expression strings from the list.
    	
    	int size1 = arrConstructorXPathParts.size();

    	List<String> list1 = new ArrayList<String>();
    	    	
    	for (int idx = 0; idx < size1; idx++) {
    		String str1 = arrConstructorXPathParts.get(idx);

    		if (!"".equals(str1)) {
    			list1.add(str1); 
    		}
    	}

    	if (list1.size() != size1) {
    		arrConstructorXPathParts = list1; 
    	}

    	insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARRAY_CONSTRUCTOR_EXPR);
    	
    	List<XPathArrayConstructor> arrConsList = m_xpathArrayConsFuncArgs.getArrayFuncArgList();
    	
    	XPathArrayConstructor xPathArrayConstructor = new XPathArrayConstructor();                 
    	xPathArrayConstructor.setArrayConstructorXPathParts(arrConstructorXPathParts);
    	xPathArrayConstructor.setIsXpathLiteralCurlyArr(m_is_xpath_literal_curly_array);
    	
    	arrConsList.add(xPathArrayConstructor);
    	
    	List<Boolean> funcArgUsedArr = m_xpathArrayConsFuncArgs.getIsFuncArgUsedArr();
    	funcArgUsedArr.add(Boolean.valueOf(false));

    	m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    			                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    	
    	m_isFunctionArgumentParse = false;

        return;
    }
    else if (tokenIs(Keywords.ARRAY) && lookahead('{', 1)) {
    	// XPath literal curly array as, function argument
    	
    	// Mutating the token queue to an XPath 3.1 literal 
    	// array form [ ... ] from array { ... }
    	
    	int queueMark1 = m_queueMark;
    	int queueMark2 = 0;
    	
    	consumeExpected(Keywords.ARRAY);
    	consumeExpected('{');
    	
    	StringBuffer strBuff = new StringBuffer();
    	String str1 = null;
    	
    	String errMesgToken = m_token; 
    	    	
    	boolean isXPathExprOk = false;
    	
    	strBuff.append("{");
    	
    	while (m_token != null) {
    	   strBuff.append(m_token + " ");
    	   str1 = (strBuff.toString()).trim();
    	   
    	   if (tokenIs('}') && (lookahead(')', 1) || lookahead(',', 1)) && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) {
    		  isXPathExprOk = true;
    		  
    		  queueMark2 = m_queueMark;
    		      		      		   
    		  break;
    	   }
    	   
    	   nextToken();
    	}
    	
    	if (isXPathExprOk) {
    		ObjectVector tokenQueue = m_ops.m_tokenQueue;
    		int size1 = tokenQueue.size();

    		List<Object> list1 = new ArrayList<Object>();

    		for (int idx = 0; idx < (queueMark1 - 1); idx++) {
    			Object obj1 = tokenQueue.elementAt(idx);
    			list1.add(obj1);
    		}

    		list1.add("[");

    		for (int idx = queueMark1 + 1; idx < queueMark2 - 1; idx++) {
    			Object obj1 = tokenQueue.elementAt(idx);
    			list1.add(obj1);
    		}

    		list1.add("]");

    		for (int idx = queueMark2; idx < size1; idx++) {
    			Object obj1 = tokenQueue.elementAt(idx);
    			list1.add(obj1);
    		}
    		
    		tokenQueue.removeAllElements();
    		int size2 = list1.size();
    		
    		for (int idx = 0; idx < size2; idx++) {
    		   tokenQueue.addElement(list1.get(idx));
    		}
    		
    		tokenQueue.setSize(size2);
    		
    		m_queueMark = queueMark1;
    		m_token = (String)(tokenQueue.elementAt(m_queueMark - 1));
    		m_tokenChar = m_token.charAt(0);
    		
    		m_is_xpath_literal_curly_array = true;
    		
    		Argument();
    		
    		m_is_xpath_literal_curly_array = false;
    		
    		m_isFunctionArgumentParse = false;
    		
    		return;
    	}
    	else {
    		error(XPATHErrorResources.ER_ARRAY_LITERAL, new Object[]{ errMesgToken + " ... " });
    	}
    }    
    else if (tokenIs('?')) {
       // A function argument placeholder, for a function call partial 
       // function application.
    	
       appendOp(2, OpCodes.XPath3OpCodes.OP_FUNC_ARG_PLACEHOLDER);
       
       consumeExpected('?');
       
       FuncArgPlaceholder funcArgPlaceholder = new FuncArgPlaceholder();
       m_funcArgPlaceHolderList.add(funcArgPlaceholder);
       
       m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
               									   m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

       m_isFunctionArgumentParse = false;

       return;
    }
    else if ((lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))) && 
    		                                                                    !((Keywords.IF).equals(m_token) || (Keywords.FUNCTION).equals(m_token))) {
       TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
       
       String funcName = null;
       
       if (lookahead('(', 1)) {
    	  funcName = m_token;
    	  nextToken();
       }
       else {
    	  funcName = m_token;
    	  nextToken();
    	  funcName += m_token;
    	  nextToken();
    	  funcName += m_token;
    	  nextToken();
       }
       
       StringBuffer strBuff = new StringBuffer();              
       String str1 = null;
       String str2 = null;
       
       strBuff.append(funcName);
       
       boolean isXPathExprOk = false;
       boolean isXPathExprOk2 = false;
       
       while (m_token != null) {
    	  strBuff.append(m_token + " ");
    	  str1 = (strBuff.toString()).trim(); 
    	  
    	  if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    		 consumeExpected(')');
    		     		 
    		 if (tokenIs('[')) {
    			strBuff = new StringBuffer();    			
    			
    			strBuff.append('[');
    			nextToken();
    			
    			while (m_token != null) {
    				strBuff.append(m_token + " ");
    				str2 = (strBuff.toString()).trim();

    				if (tokenIs(']') && StringUtil.isStrHasBalancedParentheses(str2, '[', ']')) {
    					consumeExpected(']');

    					if (tokenIs(')') || tokenIs(',')) {
    						isXPathExprOk = true;
    						
    						str2 = str2.substring(1, str2.length() - 1);

    						break;
    					}
    				}

    				nextToken();
    			}
    			
    			if (isXPathExprOk) {
    			   break;	
    			}
    		 }
    		 else if (((tokenIs(Keywords.CAST) || tokenIs(Keywords.CASTABLE) || tokenIs(Keywords.INSTANCE) 
    				                                                         || tokenIs(Keywords.TREAT)) && lookahead(Keywords.AS, 1))) {
    			while (m_token != null) {
    				if ((tokenIs(')') || tokenIs(',')) && (StringUtil.isStrHasBalancedParentheses(str1, '(', ')') ||
    						                               StringUtil.isStrHasBalancedParentheses(str1, '[', ']'))) {
    					isXPathExprOk2 = true;

    					break;
    				}
    				
    				strBuff.append(m_token + " ");
					str1 = (strBuff.toString()).trim();

					nextToken();
    			}
    			
    			if (isXPathExprOk2) {
    			   break;	
    			}
    		 }
    		 else if (tokenIs(Keywords.XPATH_ARROW_OP)) {
    			 while (m_token != null) {
    				 strBuff.append(m_token + " ");
    				 str1 = (strBuff.toString()).trim();

    				 if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) && (StringUtil.isStrHasBalancedParentheses(str1, '(', ')') &&
    						                                                          StringUtil.isStrHasBalancedParentheses(str1, '[', ']'))) {
    					 consumeExpected(')');
    					 
    					 isXPathExprOk2 = true;

    					 break;
    				 }

    				 nextToken();
    			 }
    			 
    			 if (isXPathExprOk2) {
      			    break;	
      			 }
    		 }
    		 else if ((tokenIs(')') || tokenIs(',')) && str1.startsWith(XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI)) {
    			 isXPathExprOk2 = true;
    			 
    			 break;
    		 }
    		 else {
    			 break;
    		 }
    	  }
    	  
    	  nextToken();
       }
       
       if (isXPathExprOk) {
    	   str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 
    	   str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);

    	   m_xpathFuncArgFuncCallWithPredicate = new XPathFuncArgFuncCallWithPredicate();
    	   m_xpathFuncArgFuncCallWithPredicate.setFuncCallStr(str1);
    	   m_xpathFuncArgFuncCallWithPredicate.setPredicateExprStr(str2);

    	   appendOp(2, OpCodes.XPath3OpCodes.OP_FUNC_ARG_FUNC_WITH_PREDICATE);

    	   m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    			                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    	   m_isFunctionArgumentParse = false;

    	   return;
       }
       else if (isXPathExprOk2) {
    	   appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);
    	   
    	   str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
    	   
    	   XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    	   xpathIdentityExpr.setXpathExprStr(str1);

    	   m_xpathIdentityExprList.add(xpathIdentityExpr);

    	   m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    			                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    	   m_isFunctionArgumentParse = false;

    	   return;      	  
       }
       else {
    	   restoreTokenQueueXPathParsePos(prevTokenQueuePos);   
       }
    }
    
    if (lookahead(':', 1)) {
       // XPath parse for named function reference, for XPath built-in 
   	   // functions and stylesheet functions.
       
       xpathParseNamedFuncRefNsQual(opPos);
    }
    else if (!m_token.contains(":") && m_token.contains("#") && xslFunctionService.isFuncArityWellFormed(m_token)) {
       // XPath parse for named function reference, for XPath built-in functions
    	
       xpathParseNamedFuncRefWithoutNsQual(opPos);
    }
    else if (tokenIs(Keywords.FOR) || tokenIs(Keywords.LET) || tokenIs(Keywords.SOME) 
    		                                                || tokenIs(Keywords.EVERY) || tokenIs(Keywords.IF)) {
       ExprSingle();
       
       // Check for an XPath function call, within another function call
       
       int size1 = (m_ops.m_tokenQueue).size();
       String prevTokenStr = getTokenRelative(-2);
       
       if (tokenIs(')') && (m_queueMark == size1) && ")".equals(prevTokenStr)) {
    	  m_queueMark--;
    	  m_token = prevTokenStr;
    	  m_tokenChar = m_token.charAt(0); 
       }
    }
    else if (isXPathBuiltInNodeKindExpr()) {
    	// XPath parse for expression string like text()[..],
    	// text()[..]/abc, or node() pattern equivalents.
    	
    	TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);

    	m_xpathBuiltInNodeKindExpr = new XPathBuiltInNodeKindExpr();
    	
    	String xpathPrefixStr = m_token; 
    	m_xpathBuiltInNodeKindExpr.setXpathPrefixStr(xpathPrefixStr);

    	nextToken();
    	consumeExpected('/');

    	String nodeStr = null;
    	
    	if (tokenIs(Keywords.NODETYPE_TEXT_STRING)) {
    		nodeStr = "text()";    		
    		consumeExpected(Keywords.NODETYPE_TEXT_STRING);
    	}
    	else if (tokenIs(Keywords.NODETYPE_NODE_STRING)) {
    		nodeStr = "node()";    		
    		consumeExpected(Keywords.NODETYPE_NODE_STRING);
    	}
    	else if (tokenIs(Keywords.NODETYPE_COMMENT_STRING)) {
    		nodeStr = "comment()";    		
    		consumeExpected(Keywords.NODETYPE_COMMENT_STRING);
    	}

    	m_xpathBuiltInNodeKindExpr.setNodeStr(nodeStr);

    	if (tokenIs('(')) {
    		consumeExpected('(');
    		consumeExpected(')');
    		
    		appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_BUILT_IN_NODE_KIND_EXPR);
    		
    		if (tokenIs('[')) {    			
    			consumeExpected('[');

    			StringBuffer strBuff = new StringBuffer();

    			while (m_token != null) {
    				if (!tokenIs(']')) {
    					strBuff.append(m_token + " ");    			
    					nextToken();
    				}
    				else {
    					break; 
    				}    	       	   
    			}

    			String xpathPredicateValStr = (strBuff.toString()).trim();

    			if (xpathPredicateValStr.length() > 0) {
    				m_xpathBuiltInNodeKindExpr.setXpathPredicateValStr(xpathPredicateValStr);
    			}

    			strBuff = new StringBuffer();

    			if (m_token != null) {
    				consumeExpected(']');

    				if (tokenIs('/')) {
    					consumeExpected('/');

    					int tokenQueueSize = m_ops.m_tokenQueue.size();
    					
    					while (m_token != null) {
    						if (m_queueMark < tokenQueueSize) {
    							strBuff.append(m_token + " ");

    							nextToken();
    						}
    						else {						 
    							break; 
    						}
    					}
    				}
    			}

    			String xpathSuffixValStr = (strBuff.toString()).trim();

    			if (xpathSuffixValStr.length() > 0) {
    				m_xpathBuiltInNodeKindExpr.setXpathSuffixValStr(xpathSuffixValStr);
    			}    			    			
    		}    		
    	}
    	else {
    		m_xpathBuiltInNodeKindExpr = null;
    		
    		restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		
    		Expr();
    	}
    }
    else if (tokenIs(Keywords.FUNCTION)) {
       appendOp(2, OpCodes.XPath3OpCodes.OP_INLINE_FUNCTION);
        
       XPathInlineFunction xpathInlineFunc = xpathParseInlineFunctionExpr();
       
       m_xpath_inlineFuncStack.push(xpathInlineFunc);
    }    
    else if ((((m_tokenChar == '\'') || (m_tokenChar == '"') || isNumericLiteral(m_token) || tokenIs('.')) && 
    		                                                                       (lookahead(')', 1) || lookahead(',', 1))) 
    		                                                                   || (tokenIs('$') && (lookahead(')', 2) || lookahead(',', 2)))) {
       // An XPath function argument, is one of the following:
       // literal, variable reference, context item string value "."
    	
       OrExpr();
    }           
    else {    	
    	TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);

    	StringBuffer strBuff = new StringBuffer();

    	if (tokenIs('$') && lookahead('(', 2)) {
    		// An XPath function argument is a dynamic function call

    		boolean status1 = xpathParseFuncArgDfc(opPos);

    		if (status1) {
    			return;  
    		}
    		else {
    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		}
    	}

    	while (!tokenIs(',') && !(tokenIs(')') && lookahead(null, 1)) && (m_token != null)) {
    		strBuff.append(m_token);

    		if (tokenIs(Keywords.IS) && (lookahead(',', 1) || lookahead(')', 1))) {
    			consumeExpected(Keywords.IS);

    			error(XPATHErrorResources.ER_IS_EXPR_1, new Object[]{ m_token });
    		}    	  
    		else if (tokenIs(Keywords.IS) && lookahead('(', 1) && lookahead(')', 2)) {    		      		  
    			if (lookahead(',', 3) || lookahead(')', 3)) {
    				/**
    				 * An XPath operator 'is' second operand is an empty sequence,
    				 * therefore the result of XPath 'is' operator evaluation is
    				 * an empty sequence.
    				 */

    				consumeExpected(Keywords.IS);

    				consumeExpected('('); 
    				consumeExpected(')');

    				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    				List<String> seqConstructorXPathParts = new ArrayList<String>();
    				seqConstructorXPathParts.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

    				List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
    				XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    				xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	

    				seqConsList.add(xPathSeqConstructor);

    				List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    				funcArgUsedSeq.add(Boolean.valueOf(false));

    				m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    						                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    				m_isFunctionArgumentParse = false;

    				return;
    			}
    		}

    		nextToken();
    	}

    	String xpathExprStr = strBuff.toString();
    	int idx = xpathExprStr.lastIndexOf('/');

    	if (idx != -1) {
    		String xpathPrefixStr = xpathExprStr.substring(0, idx);    	  
    		String xpathSuffixStr = xpathExprStr.substring(idx + 1);
    		
    		Pattern pattern1 = Pattern.compile(".*(text|node|comment)\\(\\s*\\)");
    		Matcher matcher1 = pattern1.matcher(xpathSuffixStr);
    		
    		Pattern pattern2 = Pattern.compile("(.*\\(\\)|.*\\(\\.\\))");
    		Matcher matcher2 = pattern2.matcher(xpathSuffixStr);

    		if (xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI) || 
										    				xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI) ||
										    				xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI) ||
										    				xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI)) {
    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);

    			Expr(); 
    		}
    		else if ((isXPathBuiltInFunctionCall(xpathPrefixStr) || xpathPrefixStr.startsWith("/") 
    				                                             || "".equals(xpathPrefixStr)) && matcher1.matches()) {
    			appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_BUILT_IN_NODE_KIND_EXPR);

    			if (xpathPrefixStr.endsWith("/")) {
    				xpathPrefixStr = xpathPrefixStr.substring(0, xpathPrefixStr.length() - 1);
    				xpathSuffixStr = ".//" + xpathSuffixStr;
    			}
    			else if ("".equals(xpathPrefixStr)) {
    				xpathPrefixStr = "/"; 
    			}

    			m_xpathBuiltInNodeKindExpr = new XPathBuiltInNodeKindExpr();    		      		  
    			m_xpathBuiltInNodeKindExpr.setNodeStr(xpathSuffixStr);    		  

    			if (xpathPrefixStr.length() > 0) {
    				m_xpathBuiltInNodeKindExpr.setXpathPrefixStr(xpathPrefixStr);
    			}    		  
    		}
    		else if (!isStrHasXPathAxisNamePrefix(xpathSuffixStr) && matcher2.matches()) {    		      		  
    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_XPATH_EXPR_WITH_FUNC_CALL_SUFFIX);    		  

    			m_xpathExprWithFuncCallSuffix = new XPathExprFunctionCallSuffix();
    			m_xpathExprWithFuncCallSuffix.setXPathExprStr(xpathExprStr);    		  
    		}
    		else {
    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);

    			Expr();
    		}
    	}
    	else {
    		restoreTokenQueueXPathParsePos(prevTokenQueuePos);

    		if ((tokenIs(Keywords.NODETYPE_TEXT_STRING) || tokenIs(Keywords.NODETYPE_NODE_STRING) || tokenIs(Keywords.NODETYPE_COMMENT_STRING)) 
    				                                      && lookahead('(', 1) && lookahead(')', 2) && lookahead(')', 3)) {
    			appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_BUILT_IN_NODE_KIND_EXPR);    		       		   

    			m_xpathBuiltInNodeKindExpr = new XPathBuiltInNodeKindExpr();    		      		  
    			m_xpathBuiltInNodeKindExpr.setNodeStr(m_token + "(" + ")");

    			nextToken();

    			consumeExpected('(');
    			consumeExpected(')');
    		}
    		else {    		   
    			Expr();
    		}
    	}
    }
    
    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    m_isFunctionArgumentParse = false;
    
  }

 /**
   * FunctionCall    ::=    FunctionName '(' ( Argument ( ',' Argument)*)? ')'
   *
   * @return true if, and only if, a FunctionCall was matched
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected boolean FunctionCall() throws javax.xml.transform.TransformerException
  {

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  if (lookahead(':', 1))
	  {
		  if (tokenIs(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI)) 
		  {
			  nextToken();
			  consumeExpected(':');

			  int funcTok = getFunctionToken(m_token, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);

			  if (funcTok == -1)
			  {
				  error(XPATHErrorResources.ER_COULDNOT_FIND_FUNCTION,
						  											 new Object[] {"{" + XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI + "}" + m_token + "()"});
			  }
			  
			  m_xpath_func_name = m_token;
			  
			  m_xpath_func_namespace = XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI; 

			  switch (funcTok)
			  {
			  case OpCodes.NODETYPE_PI :
			  case OpCodes.NODETYPE_COMMENT :
			  case OpCodes.NODETYPE_TEXT :
			  case OpCodes.NODETYPE_NODE :
			  case OpCodes.NODETYPE_ATTRIBUTE :
				  // Node type tests look like function calls, but they're not
				  return false;
			  default :
				  appendOp(3, OpCodes.OP_FUNCTION);

				  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, funcTok);
			  }

			  nextToken();
		  }
		  else if (tokenIs(XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI)) 
		  {
			  nextToken();
			  consumeExpected(':');

			  int funcTok = getFunctionToken(m_token, XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI);

			  if (funcTok == -1)
			  {
				  error(XPATHErrorResources.ER_COULDNOT_FIND_FUNCTION,
						  											 new Object[] {"{" + XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI + "}" + m_token + "()"});
			  }
			  
			  m_xpath_func_name = m_token;
			  
			  m_xpath_func_namespace = XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI;

			  switch (funcTok)
			  {
			  case OpCodes.NODETYPE_PI :
			  case OpCodes.NODETYPE_COMMENT :
			  case OpCodes.NODETYPE_TEXT :
			  case OpCodes.NODETYPE_NODE :
			  case OpCodes.NODETYPE_ATTRIBUTE :
				  // Node type tests look like function calls, but they're not
				  return false;
			  default :
				  appendOp(3, OpCodes.OP_FUNCTION);

				  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, funcTok);
			  }

			  nextToken();
		  }
		  else if (tokenIs(XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI)) 
		  {
			  nextToken();
			  consumeExpected(':');

			  int funcTok = getFunctionToken(m_token, XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI);

			  if (funcTok == -1)
			  {
				  error(XPATHErrorResources.ER_COULDNOT_FIND_FUNCTION,
						                                             new Object[] {"{" + XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI + "}" + m_token + "()"});
			  }
			  
              m_xpath_func_name = m_token;
			  
			  m_xpath_func_namespace = XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI;

			  switch (funcTok)
			  {
			  case OpCodes.NODETYPE_PI :
			  case OpCodes.NODETYPE_COMMENT :
			  case OpCodes.NODETYPE_TEXT :
			  case OpCodes.NODETYPE_NODE :
			  case OpCodes.NODETYPE_ATTRIBUTE :
				  // Node type tests look like function calls, but they're not
				  return false;
			  default :
				  appendOp(3, OpCodes.OP_FUNCTION);

				  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, funcTok);
			  }

			  nextToken();
		  }
		  else if (tokenIs(XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI)) 
		  {
			  nextToken();
			  consumeExpected(':');

			  int funcTok = getFunctionToken(m_token, XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI);

			  if (funcTok == -1)
			  {
				  error(XPATHErrorResources.ER_COULDNOT_FIND_FUNCTION,
						                                             new Object[] {"{" + XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI + "}" + m_token + "()"});
			  }
			  
              m_xpath_func_name = m_token;
			  
			  m_xpath_func_namespace = XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI;

			  switch (funcTok)
			  {
			  case OpCodes.NODETYPE_PI :
			  case OpCodes.NODETYPE_COMMENT :
			  case OpCodes.NODETYPE_TEXT :
			  case OpCodes.NODETYPE_NODE :
			  case OpCodes.NODETYPE_ATTRIBUTE :
				  // Node type tests look like function calls, but they're not
				  return false;
			  default :
				  appendOp(3, OpCodes.OP_FUNCTION);

				  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, funcTok);
			  }

			  nextToken();
		  }
		  else {
			  // XPath parse for the, function call patterns like, xs:type(..),
			  // ns0:func(..) and Xalan-J extension functions.
			  
			  appendOp(4, OpCodes.OP_CONSTRUCTOR_STYLESHEET_EXT_FUNCTION);
			  
			  m_xpath_func_namespace = m_token;

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, m_queueMark - 1);

			  nextToken();
			  consumeExpected(':');
			  
			  m_xpath_func_name = m_token;

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 2, m_queueMark - 1);

			  nextToken();
		  }
	  }
	  else
	  {
		  int funcTok = getFunctionToken(m_token, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);

		  if (funcTok == -1)
		  {
			  error(XPATHErrorResources.ER_COULDNOT_FIND_FUNCTION,
					                                             new Object[]{"{" + XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI + "}" + m_token + "()"});
		  }
		  
		  m_xpath_func_name = m_token;
		  
		  m_xpath_func_namespace = XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI;

		  switch (funcTok)
		  {		  
		  case OpCodes.NODETYPE_PI :
		  case OpCodes.NODETYPE_COMMENT :
		  case OpCodes.NODETYPE_TEXT :
		  case OpCodes.NODETYPE_NODE :
		  case OpCodes.NODETYPE_ATTRIBUTE :
			  // Node type tests look like function calls, but they're not
			  return false;
		  default :
			  appendOp(3, OpCodes.OP_FUNCTION);

			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1, funcTok);
		  }

		  nextToken();
	  }

	  consumeExpected('(');

	  while (!tokenIs(')') && m_token != null)
	  {
		  if (tokenIs(','))
		  {
			  error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_PRECEDING_ARG, null);  //"Found ',' but no preceding argument!");
		  }

		  Argument();

		  if (!m_isParseSequenceTypeExprWithUserDefinedType && !tokenIs(')'))
		  {
			  consumeExpected(',');

			  if (tokenIs(')'))
			  {
				  error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_FOLLOWING_ARG,
						  null);  //"Found ',' but no following argument!");
			  }
		  }
	  }

	  if (!m_isParseSequenceTypeExprWithUserDefinedType) {
		  consumeExpected(')');
	  }
	  else {
		  m_isParseSequenceTypeExprWithUserDefinedType = false;	
	  }

	  if (tokenIs('(')) {
		  /**
		   * XPath parse for a possible function argument literal list suffix. 
		   * This can handle an XPath function call syntax like prefix:func1(args1)(args2), 
		   * where an XPath expression syntax prefix:func1(args1) returns a function item 
		   * that can be called with it's required arguments (i.e, args2).
		   */

		  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_FUNC_CALL_EXTENDED_ARG);

		  consumeExpected('(');

		  List<String> funcArgrgXPathExprStrList = new ArrayList<String>();

		  while (!tokenIs(')') && m_token != null)
		  {
			  if (tokenIs(','))
			  {
				  error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_PRECEDING_ARG, null);
			  }

			  StringBuffer strBuff = new StringBuffer();
			  
			  while (!(tokenIs(',') || tokenIs(')')) && m_token != null) {
				  strBuff.append(m_token);
				  nextToken();
			  }

			  String strValue = strBuff.toString();
			  
			  if (strValue.length() > 0) {
				  funcArgrgXPathExprStrList.add(strValue);
			  }

			  if (!tokenIs(')'))
			  {
				  consumeExpected(',');

				  if (tokenIs(')'))
				  {
					  error(XPATHErrorResources.ER_FOUND_COMMA_BUT_NO_FOLLOWING_ARG, null);
				  }
			  }
		  }

		  m_xpathExprFuncCallExtendedArg = new XPathExprFuncCallExtendedArg();    	
		  
		  if (funcArgrgXPathExprStrList.size() > 0) {    		
			  m_xpathExprFuncCallExtendedArg.setFunctionArgXPathExprStrList(funcArgrgXPathExprStrList);
		  }

		  consumeExpected(')');

		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
				                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
	  }

	  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
	  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH,m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
			                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

	  return true;
  }

  // ============= GRAMMAR FUNCTIONS =================

  /**
   *
   * LocationPath ::= RelativeLocationPath
   * | AbsoluteLocationPath
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void LocationPath() throws javax.xml.transform.TransformerException
  {

	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
	  
	  if (isXPathBuiltInNodeKindExpr()) {		  		  
		  // XPath parse for expression string like text()[..],
		  // text()[..]/abc, or node() pattern equivalents.
		  
		  TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
		  
		  m_xpathBuiltInNodeKindExpr = new XPathBuiltInNodeKindExpr();
		  
		  ObjectVector tokenQueue = m_ops.m_tokenQueue;		  		  
		  String str1 = (String)(tokenQueue.elementAt(m_queueMark - 1));
		  String str2 = null;
		  
		  if ((m_queueMark - 2) >= 0) {
		     str2 = (String)(tokenQueue.elementAt(m_queueMark - 2));
		  }
		  
		  String xpathPrefixStr = (str2 != null) ? (str2 + str1) : str1;
		  m_xpathBuiltInNodeKindExpr.setXpathPrefixStr(xpathPrefixStr);
		  
		  nextToken();
		  consumeExpected('/');
		  
		  String nodeStr = null;
		  
		  if (tokenIs(Keywords.NODETYPE_TEXT_STRING)) {
			  nodeStr = "text()";
			  consumeExpected(Keywords.NODETYPE_TEXT_STRING);
		  }
		  else if (tokenIs(Keywords.NODETYPE_NODE_STRING)) {
			  nodeStr = "node()";
			  consumeExpected(Keywords.NODETYPE_NODE_STRING);
		  }
		  else if (tokenIs(Keywords.NODETYPE_COMMENT_STRING)) {
			  nodeStr = "comment()";
			  consumeExpected(Keywords.NODETYPE_COMMENT_STRING);
		  }

		  m_xpathBuiltInNodeKindExpr.setNodeStr(nodeStr);

		  if (tokenIs('(')) {
			  consumeExpected('(');
			  consumeExpected(')');
			  
			  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH_BUILT_IN_NODE_KIND_EXPR);
			  
			  if (tokenIs('[')) {				  
				  consumeExpected('[');
				  
				  StringBuffer strBuff = new StringBuffer();
				  
				  while (m_token != null) {
					  if (!tokenIs(']')) {
						  strBuff.append(m_token + " ");
						  nextToken();
					  }
					  else {
						  break; 
					  }    	       	   
				  }

				  String xpathPredicateValStr = (strBuff.toString()).trim();
				  
				  if (xpathPredicateValStr.length() > 0) {
					  m_xpathBuiltInNodeKindExpr.setXpathPredicateValStr(xpathPredicateValStr);
				  }

				  strBuff = new StringBuffer();
				  
				  if (m_token != null) {
					  consumeExpected(']');
					  
					  if (tokenIs('/')) {
						  consumeExpected('/');
						  
						  while (m_token != null) {
							  strBuff.append(m_token + " ");
							  nextToken();  
						  }
					  }
				  }

				  String xpathSuffixValStr = (strBuff.toString()).trim();
				  
				  if (xpathSuffixValStr.length() > 0) {
					  m_xpathBuiltInNodeKindExpr.setXpathSuffixValStr(xpathSuffixValStr);
				  }
			  }
			  
			  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                          m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

              return;
		  }
		  else {
			  m_xpathBuiltInNodeKindExpr = null;
			  
			  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
		  }		  
	}

    appendOp(2, OpCodes.OP_LOCATIONPATH);

    boolean seenSlash = tokenIs('/');

    if (seenSlash)
    {
      appendOp(4, OpCodes.FROM_ROOT);

      // Tell how long the step is without the predicate
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 2, 4);
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 1, OpCodes.NODETYPE_ROOT);

      nextToken();
    } 
    else if (m_token == null) {
      error(XPATHErrorResources.ER_EXPECTED_LOC_PATH_AT_END_EXPR, null);
    }

    if (m_token != null)
    {
      if (tokenIs(Keywords.MULT) && seenSlash) {
    	 String str1 = getTokenRelative(0);
    	 
    	 if (str1 != null) {
    		 try {
    			 new BigDecimal(str1);

    			 error(XPATHErrorResources.ER_UNEXPECTED_NUMERIC_LITERAL, new Object[]{ str1 });
    		 }
    		 catch (NumberFormatException ex) {
    			 // No op 
    		 }

    		 if ((str1.startsWith("'") && str1.endsWith("'")) || (str1.startsWith("\"") && str1.endsWith("\""))) {
    			 error(XPATHErrorResources.ER_UNEXPECTED_STRING_LITERAL, new Object[]{ str1 }); 
    		 }

    		 if ("$".equals(str1)) {
    			 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ str1 }); 
    		 }
    	 }
      }
    	
      if (!RelativeLocationPath() && !seenSlash)
      {                
         throw new javax.xml.transform.TransformerException("XPST0003 : A location path was expected, but the following token was encountered " 
                                                                                                                      + m_token + ".", m_sourceLocator);
      }
    }

    m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH,m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   *
   * RelativeLocationPath ::= Step
   * | RelativeLocationPath '/' Step
   * | AbbreviatedRelativeLocationPath
   *
   * @returns true if, and only if, a RelativeLocationPath was matched
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected boolean RelativeLocationPath()
               throws javax.xml.transform.TransformerException
  {    	   
	  
	if (!Step())
    {
      return false;
    }

    while (tokenIs('/'))
    {
      nextToken();

      if (!Step())
      {    	  
    	if (!isXPathPatternExcludeTrailingNodeFunctions() && ((m_tokenChar == '$') && (lookahead('(', 2)))) {
            // XPath parse for expression like /a/b/$func(..), i.e an XPath path expression 
    		// with a dynamic function call suffix.
    		
    		String xpathOneStr = "";
    		String xpathTwoStr = "";
    		
    		for (int idx = 0; idx < (m_queueMark - 2); idx++) {
    		   xpathOneStr += (String)(m_ops.m_tokenQueue.elementAt(idx)); 
    		}
    		
    		// XPath dynamic function call expression, string accumulation
    		xpathTwoStr += m_token;
    		nextToken();
    		xpathTwoStr += m_token;
    		nextToken();
    		xpathTwoStr += m_token;
    		nextToken();
    		
    		while (m_token != null) {
     		   xpathTwoStr += m_token;
     		   nextToken();     		   
     	    }
    		
    		m_xpathExprFunctionSuffix = new XPathExprFunctionSuffix();    	   
     	    m_xpathExprFunctionSuffix.setXPathOneStr(xpathOneStr);
     	    m_xpathExprFunctionSuffix.setXPathTwoStr(xpathTwoStr);
     	   
     	    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
     	    
     	    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                        m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    	}
    	else if (!(m_ops.m_currentPattern.equals("./") || m_ops.m_currentPattern.endsWith("comment()") 
    			                                                                          || m_ops.m_currentPattern.endsWith("text()"))) {
           // RelativeLocationPath can't end with a trailing '/'
           // "Location step expected following '/' or '//'"
           error(XPATHErrorResources.ER_EXPECTED_LOC_STEP, null);
    	}
      }
    }

    return true;
  }

  /**
   *
   * Step    ::=    Basis Predicate
   * | AbbreviatedStep
   *
   * @returns false if step was empty (or only a '/'); true, otherwise
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected boolean Step() throws javax.xml.transform.TransformerException
  {
    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
	
	boolean doubleSlashCheck1 = false;		
    
    ObjectVector objectVector = m_ops.getTokenQueue();
    int size1 = objectVector.size();        
    
    if ((m_queueMark <= size1) && (m_queueMark >= 4)) {
       // Check, whether an XPath sub expression is $var/....
    	
       Object obj1 = objectVector.elementAt(m_queueMark - 4);
       Object obj2 = objectVector.elementAt(m_queueMark - 2);
       
       String str1 = getStrValueFromTokenObj(obj1);
       String str2 = getStrValueFromTokenObj(obj2);
       
       if ("$".equals(str1) && "/".equals(str2)) {
    	  doubleSlashCheck1 = true; 
       }
    }
    
    // String value, for the previous token
    String prevToken1 = getTokenRelative(-2);
    
    // String value, for the token previous to the previous token
    String prevToken2 = getTokenRelative(-3);
    
    boolean doubleSlash = false;
    
    if (!doubleSlashCheck1 && "/".equals(prevToken1) && !"..".equals(prevToken2)
    		                                         && (tokenIs(Keywords.FROM_DESCENDANTS_STRING)) 
    		                                         && lookahead("::", 1) && lookahead('*', 2)) {
       /**
        * An XPath sub expression /descendant::* is equivalent to //* ,
        * provided that an XPath sub expression is not like, $var/descendant:: etc.  
        */
    	
       consumeExpected(Keywords.FROM_DESCENDANTS_STRING);
       
       doubleSlash = true;
    }
    
    if (!doubleSlash) {
       doubleSlash = tokenIs('/');
    }

    // At most a single '/' before each Step is consumed by caller; if the
    // first thing is a '/', that means we had '//' and the Step must not
    // be empty.
    if (doubleSlash)
    {
      nextToken();      
      
      appendOp(2, OpCodes.FROM_DESCENDANTS_OR_SELF);

      // Have to fix up for patterns such as '//@foo' or '//attribute::foo',
      // which translate to 'descendant-or-self::node()/attribute::foo'.
      // notice I leave the '/' on the queue, so the next will be processed
      // by a regular step pattern.

      // Make room for telling how long the step is without the predicate
      m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH,m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.NODETYPE_NODE);
      m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

      // Tell how long the step is without the predicate
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

      // Tell how long the step is with the predicate
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

      opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    }

    if (tokenIs("."))
    {
      nextToken();

      if (tokenIs('['))
      {
        error(XPATHErrorResources.ER_PREDICATE_ILLEGAL_SYNTAX, null);  //"'..[predicate]' or '.[predicate]' is illegal syntax.  Use 'self::node()[predicate]' instead.");
      }

      appendOp(4, OpCodes.FROM_SELF);

      // Tell how long the step is without the predicate
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 2,4);
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 1, OpCodes.NODETYPE_NODE);
    }
    else if (tokenIs(".."))
    {
      nextToken();
      
      appendOp(4, OpCodes.FROM_PARENT);

      // Tell how long the step is without the predicate
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 2,4);
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 1, OpCodes.NODETYPE_NODE);
    }

    // There is probably a better way to test for this transition    
    else if (tokenIs('*') || tokenIs('@') || tokenIs('_')
                                          || (m_token!= null && Character.isLetter(m_token.charAt(0))))
    {
      Basis();

      while (tokenIs('['))
      {
        Predicate();
      }

      // Tell how long the entire step is.
      m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                  m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos); 
    }
    else
    {
      // No Step matched - that's an error if previous thing was a '//'
      if (doubleSlash)
      {
        // "Location step expected following '/' or '//'"
        error(XPATHErrorResources.ER_EXPECTED_LOC_STEP, null);
      }

      return false;
    }

    return true;
  }

  /**
   *
   * Basis    ::=    AxisName '::' NodeTest
   * | AbbreviatedBasis
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Basis() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    int axesType = 0;
    
    boolean funcMatchFound = false;
    
    ExpressionNode exprParent = (ExpressionNode)m_sourceLocator;
    
    if (exprParent instanceof ElemTemplateElement) {
    	if (exprParent instanceof ElemTextLiteral) {
    	   exprParent = ((ElemTemplateElement)exprParent).getParentElem();	
    	}
    	
        m_xpathDefaultNamespace = getXPathDefaultNamespace((ElemTemplateElement)exprParent);
    }

    if (lookahead("::", 1))
    {
    	String axesName = m_token;	
    	axesType = AxisName();

    	nextToken();      
    	nextToken();

    	if ((Keywords.FROM_ANCESTORS_STRING).equals(axesName) || (Keywords.FROM_ANCESTORS_OR_SELF_STRING).equals(axesName) || 
						    			(Keywords.FROM_CHILDREN_STRING).equals(axesName) || (Keywords.FROM_DESCENDANTS_STRING).equals(axesName) || 
						    			(Keywords.FROM_DESCENDANTS_OR_SELF_STRING).equals(axesName) || (Keywords.FROM_FOLLOWING_STRING).equals(axesName) || 
						    			(Keywords.FROM_FOLLOWING_SIBLINGS_STRING).equals(axesName) || (Keywords.FROM_PARENT_STRING).equals(axesName) || 
						    			(Keywords.FROM_PRECEDING_STRING).equals(axesName) || (Keywords.FROM_PRECEDING_SIBLINGS_STRING).equals(axesName) || 
						    			(Keywords.FROM_SELF_STRING).equals(axesName)) {

    		if ((m_xpathDefaultNamespace != null) && !tokenIs(m_xpathDefaultNamespace)) {    			
    			mutateTokenQueue(new String[] { m_xpathDefaultNamespace, ":" }, 0, m_queueMark - 1, 2);
    			
    			m_token = m_xpathDefaultNamespace;
    			m_tokenChar = m_xpathDefaultNamespace.charAt(0);
    		}
    	}
    	
    	TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    	
    	if (lookahead('/', 1)) {
    	   nextToken();
    	   
    	   consumeExpected('/');
    	   
    	   if (tokenIs('(') && lookahead(Keywords.FOR, 1) || lookahead(Keywords.LET, 1) 
    			                                          || lookahead(Keywords.SOME, 1) || lookahead(Keywords.EVERY, 1)
    			                                          || lookahead(Keywords.IF, 1)) {
    		  StringBuffer strBuff = new StringBuffer();
    		  String str1 = null;
    		  String str2 = null;
    		  
    		  ObjectVector tokenQueue = m_ops.getTokenQueue();
    		  
    		  for (int idx = 0; idx < (m_queueMark - 2); idx++) {
    			 Object obj1 = tokenQueue.elementAt(idx);
    			 String str_a = getStrValueFromTokenObj(obj1);
    			 
    			 strBuff.append(str_a + " ");
    		  }
    		  
    		  str1 = (strBuff.toString()).trim();    		  
    		  strBuff = new StringBuffer();
    		  
    		  boolean isXPathExprOk = false;
    		  
    		  while (m_token != null) {
    			 strBuff.append(m_token + " ");
    			 str2 = (strBuff.toString()).trim();
    			 
    			 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    				consumeExpected(')');
    				
    				str2 = (str2.substring(1, str2.length() - 1)).trim();
    				
    				isXPathExprOk = true;
    				
    				break;
    			 }
    			 
    			 nextToken();
    		  }
    		  
    		  if (isXPathExprOk) {    			  
    			  Lexer.resetXPathOpMap(m_expression, m_ops);
    			  
    			  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_STEP_EXPR1);

    	    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 
    	    	  str2 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str2);
    	    	  
    	    	  m_xpath3_step_expr = new XPath3StepExpr();
    	    	  
    	    	  m_xpath3_step_expr.setStr1(str1);
    	    	  m_xpath3_step_expr.setStr2(str2);
    	    	  
    	    	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                              m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    	    	  
    	    	  return;
    		  }
    		  else {
    			  restoreTokenQueueXPathParsePos(prevTokenQueuePos);  
    		  }
    	   }
    	   else {
    		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    	   }
    	}
    }
    else if (tokenIs('@'))
    {
    	axesType = OpCodes.FROM_ATTRIBUTES;

    	appendOp(2, axesType);
    	
    	nextToken();            
    }
    else if (tokenIs(Keywords.NODETYPE_ATTRIBUTE_STRING) && lookahead('(', 1))
    {    	    	    	    	
    	// Added for XSLT 3.0
    	
    	axesType = OpCodes.FROM_ATTRIBUTES;

    	appendOp(2, axesType);
    	
    	consumeExpected(Keywords.NODETYPE_ATTRIBUTE_STRING);    	
    	consumeExpected('(');
    	    	
    	if (lookahead(')', 1)) {
    		if (tokenIs(')') && m_op_group_parse) {    			
    			m_token = Keywords.NODETYPE_ANYELEMENT_STRING;
    			m_tokenChar = '*';
    		}
    		else {
    			String token1 = m_token;

    			nextToken();

    			m_queueMark--;
    			m_token = token1;
    			m_tokenChar = m_token.charAt(0);  
    		}
    	}
    	else {
    		m_token = Keywords.NODETYPE_ANYELEMENT_STRING;
    		m_tokenChar = '*';
    	}
    }
    else if (!isXPathPatternExcludeTrailingNodeFunctions() && (lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))))
    {
    	TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
    	
    	funcMatchFound = FunctionCall();
    	
    	if (funcMatchFound && (m_token != null)) {    		
    	   restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    	   
    	   axesType = OpCodes.FROM_CHILDREN;

           appendOp(2, axesType);
    	}
    	else if (funcMatchFound) {    	   
    	   m_queueMark = 0;
    	   m_tokenChar = 0;
    	   m_token = null;
    	   
    	   nextToken();
    	   
    	   int scanOneEndPos = 0;
    	   int scanTwoStartPos = 0;
    	   
    	   if (prevTokenQueuePos.getQueueMark() > 2) {
    		   scanOneEndPos = (prevTokenQueuePos.getQueueMark() - 2);
    		   scanTwoStartPos = prevTokenQueuePos.getQueueMark();
    	   }
    	   else if (prevTokenQueuePos.getQueueMark() > 1) {
    		   scanOneEndPos = (prevTokenQueuePos.getQueueMark() - 1);
    		   scanTwoStartPos = prevTokenQueuePos.getQueueMark();
    	   }
    	   
    	   String xpathOneStr = "";
    	   String xpathTwoStr = "";
    	   xpathOneStr = m_token;
    	   
    	   while (m_queueMark != scanOneEndPos) {
    		   try {
    		      nextToken();
    		   }
    		   catch (ClassCastException ex) { 
    			  handleClassCastExceptionOnNextToken(ex);
    		   }
    		   xpathOneStr += m_token; 
    	   }
    	     
    	   for (int idx = scanOneEndPos; idx < scanTwoStartPos; idx++) {
    		  nextToken(); 
    	   }
    	   
    	   while (m_token != null) {
    		   xpathTwoStr += m_token;
    		   
    		   // The following code from nextToken() function definition, 
    		   // has minor modifications for this need.
    		   
    		   if (m_queueMark < m_ops.getTokenQueueSize())
    		   {
    			   Object tokenObj = m_ops.m_tokenQueue.elementAt(m_queueMark++);
    			   
    			   if (tokenObj instanceof XString) {
    				   m_token = "'" + ((XString)tokenObj).str() + "'";  
    			   }
    			   else if (tokenObj instanceof XNumber) {
    				   XNumber xNumber = (XNumber)tokenObj;
    				   String strVal = null;
    				   
    				   if (xNumber.getXsDecimal() != null) {
    					   strVal = (xNumber.getXsDecimal()).stringValue();  
    				   }
    				   else if (xNumber.getXsDouble() != null) {
    					   strVal = (xNumber.getXsDouble()).stringValue();
    				   }
    				   else if (xNumber.getXsInteger() != null) {
    					   strVal = (xNumber.getXsInteger()).stringValue();
    				   }
    				   else {
    					   strVal = xNumber.str();  
    				   }
    				   m_token = strVal; 
    			   }
    			   else {
    				   m_token = (String)tokenObj; 
    			   }
    			   m_tokenChar = m_token.charAt(0);
    		   }
    		   else
    		   {
    			   m_token = null;
    			   m_tokenChar = 0;
    		   }
    	   }
    	   
    	   m_xpathExprFunctionSuffix = new XPathExprFunctionSuffix();    	   
    	   m_xpathExprFunctionSuffix.setXPathOneStr(xpathOneStr);
    	   m_xpathExprFunctionSuffix.setXPathTwoStr(xpathTwoStr);
    	   
    	   m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    	   
    	}
    }
    else
    {       
        axesType = OpCodes.FROM_CHILDREN;
        
        boolean isXPathDefaultNsProcessingSkip = false;
        
        if (tokenIs(Keywords.NODETYPE_NODE_STRING) && lookahead('(', 1) && lookahead(')', 2)) {
        	isXPathDefaultNsProcessingSkip = true;
        }
        
        if (!isXPathDefaultNsProcessingSkip && (m_xpathDefaultNamespace != null) 
        		                                                               && !tokenIs(m_xpathDefaultNamespace) && !lookahead(':', 1)) {        	
        	mutateTokenQueue(new String[] { m_xpathDefaultNamespace, ":" }, 0, m_queueMark - 1, 2);
        	
			m_token = m_xpathDefaultNamespace;
			m_tokenChar = m_xpathDefaultNamespace.charAt(0);        	
   	    }

        appendOp(2, axesType);
    }

    if (!funcMatchFound) {
	    // Make room for telling how long the step is without the predicate
	    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
	
	    NodeTest(axesType);
	
	    // Tell how long the step is without the predicate
	    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1,
	                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    }
   }

   /**
    * There are few known XPath parse situations within an 
    * object of this class, where during nextToken() method call 
    * a java.lang.ClassCastException needs to be handled.
    */
   protected void handleClassCastExceptionOnNextToken(ClassCastException ex) {
	  
	   String errMesg = ex.getMessage();

	   if (STRING_CLASSCAST_ERROR_MESSAGE.equals(errMesg)) {
		   Object tokenQueueObj1 = m_ops.m_tokenQueue.elementAt(m_queueMark - 1);
		   
		   m_token = "'" + tokenQueueObj1.toString() + "'";      
		   m_tokenChar = m_token.charAt(0);
	   }
   }

  /**
   *
   * Basis    ::=    AxisName '::' NodeTest
   * | AbbreviatedBasis
   *
   * @return FROM_XXX axes type, found in {@link org.apache.xpath.compiler.Keywords}.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected int AxisName() throws javax.xml.transform.TransformerException
  {

    Object val = Keywords.getAxisName(m_token);

    if (null == val)
    {
      error(XPATHErrorResources.ER_ILLEGAL_AXIS_NAME,
            new Object[]{ m_token });  //"illegal axis name: "+m_token);
    }

    int axesType = ((Integer) val).intValue();

    appendOp(2, axesType);

    return axesType;
  }

  /**
   * NodeTest    ::=    WildcardName
   * | NodeType '(' ')'
   * | 'processing-instruction' '(' Literal ? ')'
   * | 'attribute' '(' Literal ? ')'
   *
   * @param axesType FROM_XXX axes type, found in {@link org.apache.xpath.compiler.Keywords}.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void NodeTest(int axesType) throws javax.xml.transform.TransformerException
  {
	  if (tokenIs(Keywords.NODETYPE_ELEMENT_STRING) && lookahead('(', 1)) {
		  // An XPath node test, string value element() is 
		  // equivalent to '*'.
		  
		  consumeExpected(Keywords.NODETYPE_ELEMENT_STRING);
		  consumeExpected('(');
		  consumeExpected(')');
		  
		  m_queueMark--;
		  m_token = Keywords.NODETYPE_ANYELEMENT_STRING;
		  m_tokenChar = '*';
	  }
	  
	  if (lookahead('(', 1))
	  {		  		  		  		  
		  Object nodeTestOp = Keywords.getNodeType(m_token);

		  if (null == nodeTestOp)
		  {
			  error(XPATHErrorResources.ER_UNKNOWN_NODETYPE, new Object[]{ m_token });
		  }
		  else
		  {
			  nextToken();

			  int nt = ((Integer) nodeTestOp).intValue();                

			  if (nt == OpCodes.NODETYPE_DOCUMENT) {
				  nt = OpCodes.NODETYPE_ROOT;
			  }

			  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), nt);
			  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

			  consumeExpected('(');

			  if (OpCodes.NODETYPE_PI == nt)
			  {
				  if (!tokenIs(')'))
				  {
					  Literal(true);
				  }
			  }
			  
			  if (OpCodes.NODETYPE_ATTRIBUTE == nt)
			  {
				  if (!tokenIs(')'))
				  {
					  Literal(true);
				  }
			  }	

			  consumeExpected(')');
		  }
	  }
	  else if (tokenIs('.')) 
	  {
		  // Added for XPath 3.1

		  // This has been implemented to process XSL match pattern 
		  // strings, that represent xdm atomic values.
		  
		  Object nodeTestOp = Keywords.getNodeType(m_token);

		  int nt = ((Integer)nodeTestOp).intValue();

		  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), nt);
		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  consumeExpected('.');

		  if (tokenIs('[')) {
			  StringBuffer strBuff = new StringBuffer();
			  
			  consumeExpected('[');
			  
			  while (m_token != null) {
				  if (tokenIs(']')) {
					  consumeExpected(']');  
				  }
				  else {
					  strBuff.append(m_token);
					  nextToken();
				  }
			  }
		  }
	  }
	  else
	  {
		  if (tokenIs('$')) {
			 /**
			  * There's a variable reference within an XPath match pattern. We need 
			  * to replace the variable reference with the corresponding xsl:variable 
			  * attribute 'select' string.
			  */
			  
			 ObjectVector tokenQueue = m_ops.getTokenQueue();
			 int size1 = tokenQueue.size();
			 
			 if (size1 >= (m_queueMark + 1)) {
				String varName = (String)(tokenQueue.elementAt(m_queueMark));
				StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
				
				if (stylesheetRoot != null) {
				   // Find an xsl:variable declaration within stylesheet,
				   // corresponding to name 'varName'. 
					
				   ElemTemplateElement elemTemplateElement = stylesheetRoot.getFirstChildElem();
				   
				   while (elemTemplateElement != null) {
					  if (elemTemplateElement instanceof ElemVariable) {
						  ElemVariable elemVariable = (ElemVariable)elemTemplateElement;
						  
						  if (varName.equals((elemVariable.getName()).toString())) {
							  String elemVariableXPathStr = (elemVariable.getSelect()).getPatternString();
							  
							  if (elemVariableXPathStr != null) {
								  StringBuffer strBuff = new StringBuffer();
								  
								  for (int idx = 0; idx < m_queueMark - 1; idx++) {
									  String tokenStr = (String)(tokenQueue.elementAt(idx));
									  strBuff.append(tokenStr);
								  }

								  strBuff.append(elemVariableXPathStr);

								  for (int idx = m_queueMark + 1; idx < size1; idx++) {
									  String tokenStr = (String)(tokenQueue.elementAt(idx));
									  strBuff.append(tokenStr);
								  }
								  
								  m_xpath_new_pattern_str = strBuff.toString();
								  
								  return;
							  }							  
						  }
					  }
					  
					  elemTemplateElement = elemTemplateElement.getNextSiblingElem();
				   }
				}
			 }
		  }
		  
		  // Assume, an XML attribute or element name
		  
		  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.NODENAME);
		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  if (lookahead(':', 1))
		  {
			  if (tokenIs('*'))
			  {
				  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ELEMWILDCARD);
			  }
			  else
			  {
				  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);

				  // Minimalist check for an NCName. Check first character
				  // to distinguish from other possible tokens
				  
				  if (!Character.isLetter(m_tokenChar) && !tokenIs('_'))
				  {
					  // "Node test that matches either NCName:* or QName was expected."
					  error(XPATHErrorResources.ER_EXPECTED_NODE_TEST, null);
				  }
			  }

			  nextToken();
			  consumeExpected(':');
		  }
		  else
		  {
			  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.EMPTY);
		  }

		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  if (tokenIs('*'))
		  {
			  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ELEMWILDCARD);
		  }
		  else
		  {
			  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);

			  // Minimalist check for an NCName. Check first character
			  // to distinguish from other possible tokens
			  
			  if (!Character.isLetter(m_tokenChar) && !tokenIs('_'))
			  {				  
				  // "Node test that matches either NCName:* or QName was expected."
				  error(XPATHErrorResources.ER_EXPECTED_NODE_TEST, null);
			  }
		  }

		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  nextToken();
	  }
  }

  /**
   * Predicate ::= '[' PredicateExpr ']'
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Predicate() throws javax.xml.transform.TransformerException
  {
	  if (tokenIs('['))
	  {
		  m_isXPathPredicateParsingActive = true;      
		  nextToken();
		  PredicateExpr();
		  consumeExpected(']');      
		  m_isXPathPredicateParsingActive = false;
	  }
  }

  /** 
   * PredicateExpr ::= Expr
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void PredicateExpr() throws javax.xml.transform.TransformerException
  {
	  int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

	  appendOp(2, OpCodes.OP_PREDICATE);
	  
	  Expr();

	  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
	  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
	  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
			                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }

  /**
   * QName ::=  (Prefix ':')? LocalPart
   * Prefix ::=  NCName
   * LocalPart ::=  NCName
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void QName() throws javax.xml.transform.TransformerException
  {
    // Namespace
    if (lookahead(':', 1))
    {
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);
      m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

      nextToken();
      consumeExpected(':');
    }
    else
    {
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.EMPTY);
      m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
    }
    
    // Local name
    m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

    nextToken();
  }

  /**
   * NCName ::=  (Letter | '_') (NCNameChar)
   * NCNameChar ::=  Letter | Digit | '.' | '-' | '_' | CombiningChar | Extender
   */
  protected void NCName()
  {

    m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

    nextToken();
  }

  /**
   * The value of the Literal is the sequence of characters inside
   * the " or ' characters>.
   *
   * Literal  ::=  '"' [^"]* '"'
   * | "'" [^']* "'"
   * 
   * @param isNodeTypeArg                Boolean value true, if this XPath 
   *                                     literal check is for an xml PITarget, 
   *                                     or an xml attribute name.
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Literal(boolean isNodeTypeArg) throws javax.xml.transform.TransformerException
  {

	  int last = m_token.length() - 1;
	  char c0 = m_tokenChar;
	  char cX = m_token.charAt(last);
	  
	  if (((c0 == '\"') && (cX == '\"')) || ((c0 == '\'') && (cX == '\'')))
	  {		  
		  // Mutate the token to remove the quotes and have the XString object
		  // already made.
		  
		  // This is valid for an xml PITarget, and an xml 
		  // attribute as well. 
		  
		  int tokenQueuePos = m_queueMark - 1;

		  m_ops.m_tokenQueue.setElementAt(null, tokenQueuePos);

		  Object obj = new XString(m_token.substring(1, last));

		  m_ops.m_tokenQueue.setElementAt(obj, tokenQueuePos);

		  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), tokenQueuePos);
		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  nextToken();
	  }
	  else if (isNodeTypeArg) {
		  //  Check for an xml PITarget, or an xml attribute name
		  
		  int tokenQueuePos = m_queueMark - 1;
		  
		  m_ops.m_tokenQueue.setElementAt(null, tokenQueuePos);

		  Object obj = new XString(m_token);

		  m_ops.m_tokenQueue.setElementAt(obj, tokenQueuePos);

		  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), tokenQueuePos);
		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  nextToken();
	  }
	  else
	  {
		  error(XPATHErrorResources.ER_PATTERN_LITERAL_NEEDS_BE_QUOTED,
				  new Object[]{ m_token });  //"Pattern literal ("+m_token+") needs to be quoted!");
	  }
  }

  /**
   *  
   * Number := NON_SCIENTIFIC_NUMBER | SCIENTIFIC_NUMBER
   *  
   * NON_SCIENTIFIC_NUMBER ::= [0-9]+('.'[0-9]+)? | '.'[0-9]+
   * 
   * SCIENTIFIC_NUMBER := NON_SCIENTIFIC_NUMBER [e|E] [+|-]? [0-9]+  
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Number() throws javax.xml.transform.TransformerException
  {

	  if (m_token != null)
	  {    	
		  XNumber xNumber = null;

		  String str1 = "";

		  int prevQueueMark = m_queueMark;

		  try
		  {       	  
			  if ((m_token.endsWith("e") || m_token.endsWith("E")) && (lookahead(Keywords.PLUS, 1) || lookahead(Keywords.MINUS, 1))) {
				  str1 = m_token;
				  nextToken();
				  str1 += m_token;
				  nextToken();
				  str1 += m_token;
			  }
			  else {
				  str1 = m_token;
			  }

			  BigDecimal bigDecimal = new BigDecimal(str1);
			  
			  xNumber = new XNumber(bigDecimal.doubleValue());

			  if (!(str1.contains(".") || str1.contains("E") || str1.contains("e"))) {
				  // If a numeric literal doesn't contain, the characters ., E and e, 
				  // then the numeric literal is of type xs:integer.				  
				  
				  xNumber.setXsInteger(new XSInteger(str1));
			  }
			  else if (str1.contains(".") && !(str1.contains("E") || str1.contains("e"))) {
				  // If a numeric literal contains, character ., but not E and e, 
				  // then the numeric literal is of type xs:decimal.				  
				  
				  xNumber.setXsDecimal(new XSDecimal(str1));
			  }
			  else if (str1.contains("E") || str1.contains("e")) {
				  // If a numeric literal contains, character E or e, then 
				  // then the numeric literal is of type xs:double.				  
				  
				  xNumber.setXsDouble(new XSDouble(str1));
			  }
		  }
		  catch (Exception ex)
		  {
			  error(XPATHErrorResources.ER_COULDNOT_BE_FORMATTED_TO_NUMBER, new Object[]{ str1 });
		  }

		  m_ops.m_tokenQueue.setElementAt(xNumber, m_queueMark - 1);
		  
		  m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), m_queueMark - 1);
		  m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

		  nextToken();

		  if ((prevQueueMark == 1) && (m_token != null) && lookahead(null, 1)) {
			  error(XPATHErrorResources.ER_XPATH_NUMERIC_EXPR_SUFFIX, new Object[]{ m_token }); 
		  }
	  }
  }

  // ============= PATTERN FUNCTIONS =================

  /**
   *
   * Pattern  ::=  LocationPathPattern
   * | Pattern '|' LocationPathPattern
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void Pattern() throws javax.xml.transform.TransformerException
  {
	  
	  if (m_xpathDefaultNamespace != null) {
		  mutateTokenQueueXPathMatchPattern();
	  }

	  while (true)
	  {
		  LocationPathPattern();

		  if (m_xpath_new_pattern_str != null) {
			  return; 
		  }

		  if (tokenIs('|'))
		  {
			  nextToken();
		  }
		  else
		  {
			  break;
		  }
	  }
  }

  /**
   * LocationPathPattern  ::=  '/' RelativePathPattern?
   * | IdKeyPattern (('/' | '//') RelativePathPattern)?
   * | '//'? RelativePathPattern
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void LocationPathPattern() throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    final int RELATIVE_PATH_NOT_PERMITTED = 0;
    final int RELATIVE_PATH_PERMITTED     = 1;
    final int RELATIVE_PATH_REQUIRED      = 2;

    int relativePathStatus = RELATIVE_PATH_NOT_PERMITTED;

    appendOp(2, OpCodes.OP_LOCATIONPATHPATTERN);

    if (lookahead('(', 1)
            && (tokenIs(Keywords.FUNC_ID_STRING)
                || tokenIs(Keywords.FUNC_KEY_STRING)))
    {
      IdKeyPattern();

      if (tokenIs('/'))
      {
        nextToken();

        if (tokenIs('/'))
        {
          appendOp(4, OpCodes.MATCH_ANY_ANCESTOR);

          nextToken();
        }
        else
        {
          appendOp(4, OpCodes.MATCH_IMMEDIATE_ANCESTOR);
        }

        // Tell how long the step is without the predicate
        m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 2, 4);
        m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 1, OpCodes.NODETYPE_FUNCTEST);

        relativePathStatus = RELATIVE_PATH_REQUIRED;
      }
    }
    else if (tokenIs('/'))
    {
      if (lookahead('/', 1))
      {
        appendOp(4, OpCodes.MATCH_ANY_ANCESTOR);
        
        // Added this to fix bug reported by Myriam for match="//x/a"
        // patterns.  If you don't do this, the 'x' step will think it's part
        // of a '//' pattern, and so will cause 'a' to be matched when it has
        // any ancestor that is 'x'.
        nextToken();

        relativePathStatus = RELATIVE_PATH_REQUIRED;
      }
      else
      {
        appendOp(4, OpCodes.FROM_ROOT);

        relativePathStatus = RELATIVE_PATH_PERMITTED;
      }


      // Tell how long the step is without the predicate
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 2, 4);
      m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - 1, OpCodes.NODETYPE_ROOT);

      nextToken();
    }
    else
    {
      relativePathStatus = RELATIVE_PATH_REQUIRED;
    }

    if (relativePathStatus != RELATIVE_PATH_NOT_PERMITTED)
    {
      if (!tokenIs('|') && (m_token != null))
      {
        RelativePathPattern();
        
        if (m_xpath_new_pattern_str != null) {
           return;	
        }
      }
      else if (relativePathStatus == RELATIVE_PATH_REQUIRED)
      {
        // "A relative path pattern was expected."
        error(XPATHErrorResources.ER_EXPECTED_REL_PATH_PATTERN, null);
      }
    }

    m_ops.setOp(m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH), OpCodes.ENDOP);
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);
    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
  }
  
  /**
   *
   * IdKeyPattern  ::=  'id' '(' Literal ')'
   * | 'key' '(' Literal ',' Literal ')'
   * (Also handle doc())
   *
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void IdKeyPattern() throws javax.xml.transform.TransformerException
  {
    FunctionCall();
  }

  /**
   *
   * RelativePathPattern  ::=  StepPattern
   * | RelativePathPattern '/' StepPattern
   * | RelativePathPattern '//' StepPattern
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected void RelativePathPattern()
              throws javax.xml.transform.TransformerException
  {	      
    // Caller will have consumed any '/' or '//' preceding the
    // RelativePathPattern, so let StepPattern know it can't begin with a '/' 
    boolean trailingSlashConsumed = StepPattern(false);
    
    if (m_xpath_new_pattern_str != null) {
       return;	
    }

    while (tokenIs('/'))
    {
      nextToken();

      // StepPattern() may consume first slash of pair in "a//b" while
      // processing StepPattern "a".  On next iteration, let StepPattern know
      // that happened, so it doesn't match ill-formed patterns like "a///b".
      trailingSlashConsumed = StepPattern(!trailingSlashConsumed);
    }
  }

  /**
   *
   * StepPattern  ::=  AbbreviatedNodeTestStep
   *
   * @param isLeadingSlashPermitted a boolean indicating whether a slash can
   *        appear at the start of this step
   *
   * @return boolean indicating whether a slash following the step was consumed
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected boolean StepPattern(boolean isLeadingSlashPermitted)
            throws javax.xml.transform.TransformerException
  {
    return AbbreviatedNodeTestStep(isLeadingSlashPermitted);
  }

  /**
   *
   * AbbreviatedNodeTestStep    ::=    '@'? NodeTest Predicate
   *
   * @param isLeadingSlashPermitted a boolean indicating whether a slash can
   *        appear at the start of this step
   *
   * @return boolean indicating whether a slash following the step was consumed
   *
   * @throws javax.xml.transform.TransformerException
   */
  protected boolean AbbreviatedNodeTestStep(boolean isLeadingSlashPermitted)
            throws javax.xml.transform.TransformerException
  {

    int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    int axesType = 0;

    int matchTypePos = -1;

    if (tokenIs('@'))
    {
    	axesType = OpCodes.MATCH_ATTRIBUTE;

    	appendOp(2, axesType);

    	nextToken();
    }
    else if (tokenIs(Keywords.NODETYPE_ATTRIBUTE_STRING) && lookahead('(', 1) && lookahead(')', 2))
    {    	    	    	    	
    	// Added for XSLT 3.0
    	
    	axesType = OpCodes.MATCH_ATTRIBUTE;

    	appendOp(2, axesType);
    	
    	consumeExpected(Keywords.NODETYPE_ATTRIBUTE_STRING);    	
    	consumeExpected('(');
    	consumeExpected(')');

    	m_token = Keywords.NODETYPE_ANYELEMENT_STRING;
    	m_tokenChar = '*';
    }
    else if (this.lookahead("::", 1))
    {
    	if (tokenIs(Keywords.NODETYPE_ATTRIBUTE_STRING))
    	{
    		axesType = OpCodes.MATCH_ATTRIBUTE;

    		appendOp(2, axesType);
    	}
    	else if (tokenIs("child"))
    	{
    		matchTypePos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    		axesType = OpCodes.MATCH_IMMEDIATE_ANCESTOR;

    		appendOp(2, axesType);
    	}
    	else if (tokenIs("self"))
    	{
    		matchTypePos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    		axesType = OpCodes.FROM_SELF;

    		appendOp(2, axesType);
    	}
    	else
    	{
    		axesType = -1;

    		this.error(XPATHErrorResources.ER_AXES_NOT_ALLOWED,
    				new Object[]{ this.m_token });
    	}

    	nextToken();
    	nextToken();
    }
    else if (tokenIs('/'))
    {
    	if (!isLeadingSlashPermitted)
    	{
    		// "A step was expected in the pattern, but '/' was encountered."
    		error(XPATHErrorResources.ER_EXPECTED_STEP_PATTERN, null);
    	}
    	axesType = OpCodes.MATCH_ANY_ANCESTOR;

    	appendOp(2, axesType);

    	nextToken();
    }
    else
    {
    	matchTypePos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
    	axesType = OpCodes.MATCH_IMMEDIATE_ANCESTOR;

    	appendOp(2, axesType);
    }

    // Make room for telling how long the step is without the predicate
    m_ops.setOp(XPathOpMap.MAPINDEX_LENGTH, m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) + 1);

    NodeTest(axesType);

    if (m_xpath_new_pattern_str != null) {
    	return true;	
    }

    // Tell how long the step is without the predicate
    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH + 1,
    												   m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    while (tokenIs('['))
    {
    	Predicate();
    }

    boolean trailingSlashConsumed;

    // For "a//b", where "a" is current step, we need to mark operation of
    // current step as "MATCH_ANY_ANCESTOR".  Then we'll consume the first
    // slash and subsequent step will be treated as a MATCH_IMMEDIATE_ANCESTOR
    // (unless it too is followed by '//'.)
    //
    // %REVIEW%  Following is what happens today, but I'm not sure that's
    // %REVIEW%  correct behaviour.  Perhaps no valid case could be constructed
    // %REVIEW%  where it would matter?
    //
    // If current step is on the attribute axis (e.g., "@x//b"), we won't
    // change the current step, and let following step be marked as
    // MATCH_ANY_ANCESTOR on next call instead.
    if ((matchTypePos > -1) && tokenIs('/') && lookahead('/', 1))
    {
    	m_ops.setOp(matchTypePos, OpCodes.MATCH_ANY_ANCESTOR);

    	nextToken();

    	trailingSlashConsumed = true;
    }
    else
    {
    	trailingSlashConsumed = false;
    }

    // Tell how long the entire step is.
    m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    												m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    return trailingSlashConsumed;
   }
  
   public String getArrowOpRemainingXPathExprStr() {
	   return m_arrowOpRemainingXPathExprStr; 
   }
   
   /**
    * Method definition, to parse one of the XPath literals 'sequence constructor', 
    * 'square array constructor', 'curly array constructor'.
    * 
    * @param       xpathExprPartList      String array, that shall be populated with XPath 
    *                                     expression strings for the sequence, or an array.
    * @param       lParen                 This shall be one of following : '(', '[', '{'.
    * @param       rParen                 This shall be one of following : ')', ']', '}'.                        
    */
   private void xpathParseSequenceOrArrayLiteralConstructor(List<String> xpathExprPartList, char lParen, 
 		                                                                                        char rParen) throws TransformerException {	  
 	  String xpathExpr = "";	  
 	  
 	  boolean fl1 = true;
 	  
 	  while (!tokenIs(rParen)) {
 		  if (!(tokenIs(',') || tokenIs(rParen))) {
 			  xpathExpr += m_token;
 			  xpathExpr += " ";
 			  nextToken();
 			  
 			  if (tokenIs(rParen) && !StringUtil.isStrHasBalancedParentheses(lParen + xpathExpr, lParen, rParen)) {
 				  if (lookahead(null, 1)) {
 					  xpathExprPartList.add(xpathExpr.trim());
 					  
 					  break;
 				  }
 				  else if (lookahead(',', 1)) {
 					  xpathExprPartList.add(xpathExpr.trim());
 					  xpathExpr = "";
 					  
 					  break;
 				  }
 				  else if (!xpathExpr.contains(lParen+"") && tokenIs(rParen)) {
 					  xpathExprPartList.add(xpathExpr.trim());
 					  xpathExpr = "";
 					  
 					  break;
 				  }
 				  else {
 					  xpathExpr += m_token;
 					  xpathExpr += " ";
 				  }
 				  
 				  nextToken();
 				  
 				  if (tokenIs(rParen)) {
 					  if (StringUtil.isStrHasBalancedParentheses(lParen + xpathExpr + rParen, lParen, rParen) 
 							                                                                                 && !lookahead(rParen, 1)) {
 						  xpathExpr = (lParen + xpathExpr + m_token + " "); 
 						  nextToken();
 						  fl1 = false;
 					  }
 				  }
 				  else {
 					  xpathExpr += m_token;
 					  xpathExpr += " ";
 					  nextToken();
 				  }
 			  }
 			  else if (fl1){		       	    
 				  if (tokenIs(',')) {
 					  xpathExprPartList.add(xpathExpr.trim());
 					  xpathExpr = "";
 					  consumeExpected(',');
 				  }
 				  
 				  continue;
 			  }
 			  else {
 				  fl1 = true;
 				  xpathExpr += m_token;
 				  xpathExpr += " ";
 				  nextToken();
 				  
 				  break;
 			  }
 		  }
 		  else if (tokenIs(',')) {
 			  xpathExprPartList.add(xpathExpr.trim());
 			  xpathExpr = "";
 			  consumeExpected(',');
 		  }
 	  } 
   }
   
   /**
    * XPath parse for literal map as function argument.
    */
   private void mapFuncArg() throws TransformerException {	  

 	  int opPos1 = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);
 	  
 	  nextToken();
 	  
 	  insertOp(opPos1, 2, OpCodes.XPath3OpCodes.OP_MAP_CONSTRUCTOR_EXPR);

 	  m_xpathMapConstructor = new XPathMapConstructor();
 	  
 	  Map<String, String> nativeMapObj = new HashMap<String, String>();                    

 	  consumeExpected('{');

 	  if (!tokenIs('}')) {
 		  while (!tokenIs('}')) {        	 
 			  String mapEntryKeyXPathExprStr = m_token; 			   			  
 			  
 			  boolean isTokenLiteral = false;
 			  
 			  if (mapEntryKeyXPathExprStr.startsWith("'") && mapEntryKeyXPathExprStr.endsWith("'")) {
 				 isTokenLiteral = true; 
 			  } 			  
 			  
 			  TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
 			 
 			  if (lookahead(':', 1) && lookahead('(', 3) && !isTokenLiteral) {
 				 /**
 				  * There's likely an, xdm map key XPath string as,
 				  * XML namespace qualified function call. This could be 
 				  * an XML Schema type constructor, function call as well.
 				  */ 				   				 
 				  
 				 nextToken(); 
 				  
 				 mapEntryKeyXPathExprStr += ":";
 				 
 				 consumeExpected(':');
 				 
 				 mapEntryKeyXPathExprStr += m_token;
 				 
 				 nextToken(); 				  				  				  				  				  				 
 				 
 				 StringBuffer strBuff = new StringBuffer();
 				 String str1 = null;
 				
 				 boolean xpathExprOk = false;
 				 
 				 while (m_token != null) {
 				    strBuff.append(m_token + " ");
 				    str1 = (strBuff.toString()).trim();
 				   
 				    if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
 				    	consumeExpected(')');
 				    	
 				    	if (tokenIs(':')) {
 				    		consumeExpected(':');
 				    		
 				    		xpathExprOk = true;
 				    		
 				    		break;
 				    	}
 				    	else {
 				    		while (m_token != null) {
 				    		   strBuff.append(m_token + " ");
 				    		   str1 = (strBuff.toString()).trim();
 				    		   
 				    		   if (tokenIs(':') && !lookahead('(', 2) && StringUtil.isStrHasBalancedParentheses(str1.substring(0, 
 				    				                                                                                             str1.length() - 1), '(', ')')) {
 				    			  consumeExpected(':');
 				    			  
 				    			  xpathExprOk = true;
 				    			  				    			  
 				    			  str1 = (str1.substring(0, str1.length() - 1)).trim(); 
 				    			  
 				    			  break;
 				    		   }
 				    		   
 				    		   nextToken();
 				    		}
 				    		
 				    		if (xpathExprOk) {
 				    		   break;	
 				    		}
 				    	}
 				    }
 				    
 				    nextToken();
 				 }
 				 
 				 if (xpathExprOk) { 					
 					str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
 					
 				    mapEntryKeyXPathExprStr += str1; 
 				 } 				 				 
 				 else {
 					 restoreTokenQueueXPathParsePos(prevTokenQueuePos);

 					 nextToken();
 					 consumeExpected(':'); 
 				 }
 			  }
 			  else if (lookahead('(', 1)) {
 				 /**
  				  * There's likely an, xdm map key XPath string as,
  				  * XPath built-in function call implicitly for XML 
  				  * namespace http://www.w3.org/2005/xpath-functions.
  				  */
 				  
 				 nextToken(); 				  				  				  				  				  				 
 				 
 				 StringBuffer strBuff = new StringBuffer();
 				 String str1 = null;
 				
 				 boolean xpathExprOk = false;
 				 
 				 while (m_token != null) {
 				    strBuff.append(m_token + " ");
 				    str1 = (strBuff.toString()).trim();
 				   
 				    if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
 				    	consumeExpected(')');
 				    	
 				    	if (tokenIs(':')) {
 				    		consumeExpected(':');
 				    		
 				    		xpathExprOk = true;
 				    		
 				    		break;
 				    	}
 				    	else {
 				    		while (m_token != null) {
 				    		   strBuff.append(m_token + " ");
 				    		   str1 = (strBuff.toString()).trim();
 				    		   
 				    		   if (tokenIs(':') && StringUtil.isStrHasBalancedParentheses(str1.substring(0, 
 				    				                                                                       str1.length() - 1), '(', ')')) {
 				    			  consumeExpected(':');
 				    			  
 				    			  xpathExprOk = true;
 				    			  				    			  
 				    			  str1 = (str1.substring(0, str1.length() - 1)).trim(); 
 				    			  
 				    			  break;
 				    		   }
 				    		   
 				    		   nextToken();
 				    		}
 				    		
 				    		if (xpathExprOk) {
 				    		   break;	
 				    		}
 				    	}
 				    }
 				    
 				    nextToken();
 				 }
 				 
 				 if (xpathExprOk) { 					
 					str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
 					
 				    mapEntryKeyXPathExprStr += str1; 
 				 } 				 				 
 				 else {
 					 restoreTokenQueueXPathParsePos(prevTokenQueuePos);

 					 nextToken();
 					 consumeExpected(':'); 
 				 }
 			  }
 			  else if (tokenIs('$')) {
 				 StringBuffer strBuff = new StringBuffer();
 				 String str1 = null;
 				 
 				 while (m_token != null) {
 					strBuff.append(m_token + " ");
 					str1 = (strBuff.toString()).trim();
 					
 					if (tokenIs(':') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')
 							         && StringUtil.isStrHasBalancedParentheses(str1, '[', ']')
 							         && StringUtil.isStrHasBalancedParentheses(str1, '{', '}')) { 						 						
 						consumeExpected(':');
 						
 						str1 = (str1.substring(0, str1.length() - 1)).trim(); 						
 						str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
 						
 						mapEntryKeyXPathExprStr = str1;
 						
 						break;
 					}
 					
 					nextToken();
 				 }
 			  }
 			  else {
 				 nextToken();
 	 			 consumeExpected(':');  
 			  }
 			  
 			  String mapEntryValueXPathExprStr = null;
 			  
 			  if (tokenIs(Keywords.MAP)) {
 				  // There's likely an XPath map constructor here, 
 				  // within this xdm map.
 				  
 				  mapEntryValueXPathExprStr = getXPathMapConstructorStrValue();
 			  }
 			  else if (tokenIs('(')) {
 				  // There's likely an XPath sequence constructor expression 
 				  // here, within this xdm map.
 				  
 				  StringBuffer strBuff = new StringBuffer();
 				  String str1 = null;
 				  
 				  while (m_token != null) {
 					 strBuff.append(m_token + " ");
 					 str1 = (strBuff.toString()).trim();
 					 
 					 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
 						consumeExpected(')');
 						
 						str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
 						
 						mapEntryValueXPathExprStr = str1; 
 						
 						break;
 					 }
 					 
 					 nextToken();
 				  }
 			  }
 			  else if (tokenIs('[')) {
 				  // There's likely an XPath square array constructor here, 
 				  // within this xdm map.
 				  
 				  mapEntryValueXPathExprStr = getXPathArrayConstructorStrValue(true); 
 			  }
 			  else if (tokenIs(Keywords.ARRAY) && lookahead('{', 1)) {
 				  // There's likely an XPath curly array constructor here, 
 				  // within this xdm map.
 				  
 				  mapEntryValueXPathExprStr = getXPathArrayConstructorStrValue(false); 
 			  }
 			  else {
 				  // An xdm map's key value here is an xdm simplified 
 				  // value.
 				  
 				  StringBuffer strBuff = new StringBuffer();
 				  strBuff.append(m_token + " ");
 				  
 				  while (!(tokenIs('}') || tokenIs(','))) {
 					  nextToken();
 					  
 					  if (!(tokenIs('}') || tokenIs(','))) {
 						  strBuff.append(m_token + " ");
 					  }
 				  }
 				  
 				  mapEntryValueXPathExprStr = (strBuff.toString()).trim(); 
 			  }
 			  
 			  if (nativeMapObj.get(mapEntryKeyXPathExprStr) == null) {
 			     nativeMapObj.put(mapEntryKeyXPathExprStr, mapEntryValueXPathExprStr);
 		      }
 		      else {
 		    	 error(XPATHErrorResources.ER_MAP_DUPLICATE_KEY, new Object[]{ mapEntryKeyXPathExprStr });
 		      }

 			  if (tokenIs(',')) {
 				  consumeExpected(','); 
 			  }
 			  else if (tokenIs(']')) {
 				  consumeExpected(']');
 				  
 				  if (tokenIs(',')) {
 					  consumeExpected(','); 
 				  }
 				  else if (tokenIs('}')) {
 					  consumeExpected('}');
 					  
 					  break;
 				  }
 			  }
 			  else if (tokenIs('}')) {
 				  consumeExpected('}');
 				  
 				  break;
 			  }
 		  }
 	  }
 	  else {
 		 consumeExpected('}');
 	  }

 	  m_xpathMapConstructor.setNativeMap(nativeMapObj);
 	  
 	  m_ops.setOp(opPos1 + XPathOpMap.MAPINDEX_LENGTH,
 			                                       m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos1);
   }
   
   /**
    * XPath parse for sequence type expressions.
    */
   private XPathSequenceTypeExpr xpathParseSequenceTypeExpr(boolean isXPathInlineFunctionParse) 
		                                                                                      throws javax.xml.transform.TransformerException {
       
	   int opPos = 0;
       
       if (!isXPathInlineFunctionParse) {
          opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH); 

          insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_TYPE_EXPR);          
       }
       
       XPathSequenceTypeExpr xpathSequenceTypeExpr = new XPathSequenceTypeExpr();
       
       XPathSequenceTypeKindTest sequenceTypeKindTest = null;
       
       TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
       
       if (tokenIs(Keywords.EMPTY_SEQUENCE) && lookahead('(', 1) && lookahead(')', 2)) {
           xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.EMPTY_SEQUENCE);
           consumeExpected(Keywords.EMPTY_SEQUENCE);
           consumeExpected('(');
           consumeExpected(')');
       }      
       else if (tokenIs(Keywords.NODETYPE_ELEMENT_STRING)) {
           sequenceTypeKindTest = constructSequenceTypeKindTestForXDMNodes(xpathSequenceTypeExpr, 
                                                                                         XPathSequenceTypeSupport.ELEMENT_KIND, 
                                                                                         isXPathInlineFunctionParse, false);          
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);          
       }
       else if (tokenIs(Keywords.NODETYPE_ATTRIBUTE_STRING)) {
           sequenceTypeKindTest = constructSequenceTypeKindTestForXDMNodes(xpathSequenceTypeExpr, 
                                                                                         XPathSequenceTypeSupport.ATTRIBUTE_KIND, 
                                                                                         isXPathInlineFunctionParse, false);          
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
       }
       else if (tokenIs(Constants.ELEMNAME_PI_STRING)) {
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.PROCESSING_INSTRUCTION_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse); 
           }          
       }
       else if (tokenIs(Keywords.NODETYPE_COMMENT_STRING)) {
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.COMMENT_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse); 
           }          
       }
       else if (tokenIs(Keywords.NODETYPE_TEXT_STRING)) {
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.TEXT_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse); 
           }          
       }
       else if (tokenIs(Keywords.NODETYPE_NAMESPACE_STRING)) {
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.NAMESPACE_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse); 
           }
       }
       else if (tokenIs(Keywords.NODETYPE_NODE_STRING)) { 
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.NODE_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);  
           }
       }
       else if (tokenIs(Keywords.ITEM_TYPE_STRING)) {
           sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.ITEM_KIND);          
           nextToken();
           consumeExpected('(');
           consumeExpected(')');
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);  
           }
       }
       else if (tokenIs(Keywords.FUNCTION)) {
    	   xpathParseFunctionItemSequenceType(xpathSequenceTypeExpr);
    	   
    	   if (m_token != null) {
    		   setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);
    		   
    		   if (m_op_group_parse && !tokenIs(')')) {
    			   m_token = ")";
    			   m_tokenChar = ')';
    		   }
    	   }
       }
       else if (tokenIs(Keywords.MAP)) {
     	   xpathParseXdmMapSequenceType(xpathSequenceTypeExpr, false);
     	   
     	   if ((m_token != null) && !tokenIs(')')) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);  
           }
       }
       else if (tokenIs(Keywords.ARRAY)) {
           xpathParseXdmArraySequenceType(xpathSequenceTypeExpr, false);
           
           if ((m_token != null) && !tokenIs(')')) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);  
           }
       }
       else if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI)) {
    	   consumeExpected(XMLConstants.W3C_XML_SCHEMA_NS_URI);
    	   consumeExpected(':');
    	 	  
           xpathParseXdmBuiltInXmlSchemaSequenceType(xpathSequenceTypeExpr, isXPathInlineFunctionParse);         
       }
       else if (tokenIs(Keywords.SCHEMA_ELEMENT)) {
    	   sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.SCHEMA_ELEMENT_KIND);
           nextToken();
           consumeExpected('(');
           
           if (lookahead(':', 1)) {
        	   sequenceTypeKindTest.setNodeNsUri(m_token);
        	   nextToken();
        	   consumeExpected(':');
        	   sequenceTypeKindTest.setNodeLocalName(m_token);
        	   nextToken();
           }
           else {
        	   sequenceTypeKindTest.setNodeLocalName(m_token);
        	   nextToken();
           }
           
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           consumeExpected(')');
       }
       else if (tokenIs(Keywords.SCHEMA_ATTRIBUTE)) {
    	   sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.SCHEMA_ATTRIBUTE_KIND);
           nextToken();
           consumeExpected('(');
           
           if (lookahead(':', 1)) {
        	   sequenceTypeKindTest.setNodeNsUri(m_token);
        	   nextToken();
        	   consumeExpected(':');
        	   sequenceTypeKindTest.setNodeLocalName(m_token);
        	   nextToken();
           }
           else {
        	   sequenceTypeKindTest.setNodeLocalName(m_token);
        	   nextToken();
           }
           
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           consumeExpected(')');
       }
       else if (tokenIs(Keywords.NODETYPE_DOCUMENT_STRING)) {
    	   sequenceTypeKindTest = new XPathSequenceTypeKindTest();
           sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.DOCUMENT_KIND);          
           nextToken();
           consumeExpected('(');           
           
           if (tokenIs(Keywords.NODETYPE_ELEMENT_STRING)) {
        	   XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();
        	   XPathSequenceTypeKindTest sequenceTypeKindTest2 = constructSequenceTypeKindTestForXDMNodes(xpathSequenceTypeExpr2, 
                       														                         XPathSequenceTypeSupport.ELEMENT_KIND, 
                       														                         isXPathInlineFunctionParse, true);
        	   sequenceTypeKindTest.setSeqTypeSubKindTest(sequenceTypeKindTest2);        	   
           }
           else if (tokenIs(Keywords.SCHEMA_ELEMENT)) {
        	   XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();
        	   XPathSequenceTypeKindTest sequenceTypeKindTest2 = constructSequenceTypeKindTestForXDMNodes(xpathSequenceTypeExpr2, 
                       														                         XPathSequenceTypeSupport.SCHEMA_ELEMENT_KIND, 
                       														                         isXPathInlineFunctionParse, true);
        	   sequenceTypeKindTest.setSeqTypeSubKindTest(sequenceTypeKindTest2);  
           }
           
           consumeExpected(')');
           
           xpathSequenceTypeExpr.setSequenceTypeKindTest(sequenceTypeKindTest);
           
           if ((m_token != null) && !(tokenIs(']') && m_isXPathPredicateParsingActive)) {
              setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);  
           }
       }
       else {    	     
    	   // XPath parse of possible user-defined schema type specified,
    	   // within the sequence type expression.
    	   
    	   xpathParseSequenceTypeExprWithUserDefinedType(xpathSequenceTypeExpr, null);

    	   if ((xpathSequenceTypeExpr.getXsSequenceTypeDefinition() == null) && 
    			                                                            ((XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(m_xpathDefaultNamespace))) {
    		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);
    		  
    		  xpathParseXdmBuiltInXmlSchemaSequenceType(xpathSequenceTypeExpr, isXPathInlineFunctionParse);
    	   }
       }
       
       if (!isXPathInlineFunctionParse) {
          m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
                                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
       }
       
       return xpathSequenceTypeExpr;
   }

   /**
    * While XPath parse for sequence type expression, check for the possibility of
    * user-defined schema type specified within the sequence type expression.
    */
   private void xpathParseSequenceTypeExprWithUserDefinedType(XPathSequenceTypeExpr xpathSequenceTypeExpr, String typeName) 
		                                                                                                  throws TransformerException {
	   m_isParseSequenceTypeExprWithUserDefinedType = true;
	   
	   StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
	   String xslSystemId = XslTransformData.m_xslSystemId;

	   String type_namespace = null;
	   String type_name = null;
	   
	   if (typeName == null) {
		   type_namespace = m_token;
		   type_name = null;
		   nextToken();
		   
		   if (":".equals(m_token)) {
			   nextToken();
			   type_name = m_token;    		  
		   }
		   else {
			   type_name = type_namespace;
			   type_namespace = null;			   
		   }
	   }
	   else {
		   type_name = typeName;
		   type_namespace = null;
	   }
	   
	   nextToken();

	   Node elemTemplateElem = stylesheetRoot.getFirstChildElem();

	   while (elemTemplateElem != null && !(Constants.ELEMNAME_IMPORT_SCHEMA_STRING).equals(elemTemplateElem.getLocalName())) {   
		   elemTemplateElem = elemTemplateElem.getNextSibling();
	   }

	   if (elemTemplateElem != null) {
		   NodeList nodeList = elemTemplateElem.getChildNodes();
		   Node xsSchemaNode = nodeList.item(0);		   

		   if (xsSchemaNode != null) {
			   // xsl:import-schema instruction's child contents specifies a literal XML Schema document
			   xpathParseImportSchemaWithChildSchemaContents(xpathSequenceTypeExpr, type_namespace, type_name, xsSchemaNode); 
		   }
		   else {
			   // An XML Schema document is available, at the uri referenced by xsl:import-schema 
			   // element's attribute 'schema-location'.			   
			   xpathParseXslImportSchemaUri(xpathSequenceTypeExpr, xslSystemId, type_namespace, type_name, elemTemplateElem);
		   }
	   }
   }

   /**
    * XPath parse for xsl:import-schema instruction, where schema details are available as child contents
    * of xsl:import-schema element.
    */
   private void xpathParseImportSchemaWithChildSchemaContents(XPathSequenceTypeExpr xpathSequenceTypeExpr, String typeNamespace,
		                                                      String typeName, Node xsSchemaNode) throws TransformerException {
	   
	   StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
	   XSModel xsModel = stylesheetRoot.getXsModel();
	   
	   if (xsModel != null) {
		   // A pre-compiled schema is available. Currently this is due to user's request
		   // for an XML input document validation via command-line option -val.
		   
		   setSchemaXsTypeDefinition(xsModel, xpathSequenceTypeExpr, typeNamespace, typeName);
	   }
	   else {
		   String xmlSchemaDocumentStr = null;
		   XSLoaderImpl xsLoader = new XSLoaderImpl();

		   try {
			   DOMImplementationLS domImplLS = (DOMImplementationLS)((DOMImplementationRegistry.newInstance()).getDOMImplementation("LS"));
			   
			   LSSerializer lsSerializer = domImplLS.createLSSerializer();
			   
			   DOMConfiguration domConfig = lsSerializer.getDomConfig();
			   domConfig.setParameter(XSL3FunctionService.XML_DOM_FORMAT_PRETTY_PRINT, Boolean.TRUE);
			   
			   xmlSchemaDocumentStr = lsSerializer.writeToString((Document)xsSchemaNode);
			   xmlSchemaDocumentStr = xmlSchemaDocumentStr.replaceFirst(XSL3FunctionService.UTF_16, XSL3FunctionService.UTF_8);
			   xmlSchemaDocumentStr = xmlSchemaDocumentStr.replaceFirst(Constants.ATTRNAME_SCHEMA, "schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\"");

			   DOMInputImpl lsInput = new DOMInputImpl();
			   lsInput.setCharacterStream(new StringReader(xmlSchemaDocumentStr));

			   xsModel = xsLoader.load(lsInput);    						

			   if (xsModel != null) {
				   setSchemaXsTypeDefinition(xsModel, xpathSequenceTypeExpr, typeNamespace, typeName);	    							    						
			   }
			   else {
				   throw new javax.xml.transform.TransformerException("FODC0005 : A valid XML schema could not be built, from child "
						   																	   + "contents of xs:import-schema instruction.", m_sourceLocator);
			   }
		   }
		   catch (Exception ex) {
			   throw new javax.xml.transform.TransformerException(ex.getMessage(), m_sourceLocator);
		   }
       }
   }
   
   /**
    * XPath parse for xsl:import-schema instruction, where schema details are available from
    * xsl:import-schema element's attribute schema-location.
    */
   private void xpathParseXslImportSchemaUri(XPathSequenceTypeExpr xpathSequenceTypeExpr, String xslSystemId,
		                                     String typeNamespace, String typeName, Node elemTemplateElem) throws TransformerException {
	   
	   StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
	   XSModel xsModel = stylesheetRoot.getXsModel();

	   if (xsModel != null) {
		   // A pre-compiled schema is available. Currently this is due to user's request
		   // for an XML input document validation via command-line option -val.
		   setSchemaXsTypeDefinition(xsModel, xpathSequenceTypeExpr, typeNamespace, typeName);
	   }
	   else {
		   XSLoaderImpl xsLoader = new XSLoaderImpl();

		   NamedNodeMap importSchemaNodeAttributes = ((Element)elemTemplateElem).getAttributes();        			   

		   if (importSchemaNodeAttributes != null) {
			   Node attrNode1 = importSchemaNodeAttributes.item(0);
			   Node attrNode2 = importSchemaNodeAttributes.item(1);	        			   	        			   	        			   

			   try {
				   URL url = null;							
				   
				   if (attrNode1 != null) {
					   URI inpUri = new URI(attrNode1.getNodeValue());
					   String stylesheetSystemId = xslSystemId;

					   if (!inpUri.isAbsolute() && (stylesheetSystemId != null)) {
						   URI resolvedUri = (new URI(stylesheetSystemId)).resolve(inpUri);
						   url = resolvedUri.toURL(); 
						   
						   if (!"namespace".equals(attrNode1.getNodeName())) {
							   xsModel = xsLoader.loadURI(url.toString());
						   }
					   }
				   }

				   if (attrNode2 != null && xsModel == null) {
					   URI inpUri = new URI(attrNode2.getNodeValue());
					   String stylesheetSystemId = xslSystemId;

					   if (!inpUri.isAbsolute() && (stylesheetSystemId != null)) {
						   URI resolvedUri = (new URI(stylesheetSystemId)).resolve(inpUri);
						   url = resolvedUri.toURL();
						   
						   if ("schema-location".equals(attrNode2.getNodeName())) {
							   xsModel = xsLoader.loadURI(url.toString());
						   }
					   }	        				  
				   }

				   if (xsModel != null) {				   
					   setSchemaXsTypeDefinition(xsModel, xpathSequenceTypeExpr, typeNamespace, typeName);
				   }
				   else {
					   throw new javax.xml.transform.TransformerException("FODC0005 : A valid XML schema could not be built, "
																						   + "from document available at uri " + url.toString() + " referenced "
																						   + "from xs:import-schema instruction.", m_sourceLocator);
				   }
			   }
			   catch (URISyntaxException ex) {
				   throw new javax.xml.transform.TransformerException("FODC0005 : The schema uri specified with XSL import-schema instruction "
						   																  + "is not a valid absolute uri, or cannot be resolved to an absolute uri.",
						   																    m_sourceLocator);   
			   }
			   catch (MalformedURLException ex) {
				   throw new javax.xml.transform.TransformerException("FODC0005 : The schema uri specified with XSL import-schema instruction "
						   																  + "is not a valid absolute uri, or cannot be resolved to an absolute uri.",
						   																    m_sourceLocator); 
			   }						
		   }
	   }
   }
   
   /**
    * Set XSTypeDefinition object instance on an XPathSequenceTypeExpr object.  
    */
   private void setSchemaXsTypeDefinition(XSModel xsModel, XPathSequenceTypeExpr xpathSequenceTypeExpr, String typeNamespace,
		   											  String typeName) throws TransformerException {
	   
	   XSTypeDefinition xsTypeDefinition = xsModel.getTypeDefinition(typeName, typeNamespace);
	   
	   if (xsTypeDefinition != null) {
		   if (!m_isFunctionArgumentParse && tokenIs(')')) {
			   consumeExpected(')');
		   }
		   
		   xpathSequenceTypeExpr.setXsSequenceTypeDefinition(xsTypeDefinition);
	   }
	   else {
		   String typeExpandedName = (typeNamespace == null) ? typeName : "{" + typeNamespace + "}:" + typeName;   
		   
		   throw new javax.xml.transform.TransformerException("FODC0005 : The schema built via xs:import-schema instruction doesn't "
		   		                                                             + "contain a type definition with expanded name " + 
				                                                                 typeExpandedName + ".", m_sourceLocator);							
	   }
   }
   
   /**
    * XPath parse for built-in XML Schema sequence type expressions.
    */
   private void xpathParseXdmBuiltInXmlSchemaSequenceType(XPathSequenceTypeExpr xpathSequenceTypeExpr, 
		                                                                                             boolean isXPathInlineFunctionParse) throws TransformerException {	  
 	   	   	  
 	  switch (m_token) {
 	     case Keywords.FUNC_BOOLEAN_STRING :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.BOOLEAN);
 	        
 	         break;
 	     case Keywords.XS_STRING :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.STRING);
 	        
 	         break; 
 	     case Keywords.XS_NORMALIZED_STRING :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NORMALIZED_STRING);
 	         
 	         break;
 	     case Keywords.XS_TOKEN :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_TOKEN);
 	         
 	         break;
 	     case Keywords.XS_DECIMAL :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DECIMAL);
 	         
 	         break; 
 	     case Keywords.XS_FLOAT :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_FLOAT);
 	         
 	         break; 
 	     case Keywords.XS_DOUBLE :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DOUBLE);
 	        
 	         break;
 	     case Keywords.XS_INTEGER :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_INTEGER);
 	         
 	         break;
 	     case Keywords.XS_NON_POSITIVE_INTEGER :
 		     xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NON_POSITIVE_INTEGER);
 		     
 		     break;
 	     case Keywords.XS_NEGATIVE_INTEGER :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NEGATIVE_INTEGER);
 			 
 			 break;
 	     case Keywords.XS_NON_NEGATIVE_INTEGER :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NON_NEGATIVE_INTEGER);
 			 
 			 break;
 	     case Keywords.XS_POSITIVE_INTEGER :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_POSITIVE_INTEGER);
 			 
 			 break;
 	     case Keywords.XS_LONG :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_LONG);
 	         
 	         break; 
 	     case Keywords.XS_INT :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_INT);
 	         
 	         break;
 	     case Keywords.XS_SHORT :
 		     xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_SHORT);
 		     
 		     break;
 	     case Keywords.XS_BYTE :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_BYTE);
 			 
 			 break;
 	     case Keywords.XS_UNSIGNED_LONG :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_LONG);
 			 
 			 break;
 	     case Keywords.XS_UNSIGNED_INT :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_INT);
 			 
 			 break;
 	     case Keywords.XS_UNSIGNED_SHORT :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_SHORT);
 			 
 			 break;
 	     case Keywords.XS_UNSIGNED_BYTE :
 			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_BYTE);
 			 
 			 break;
 	    case Keywords.XS_NOTATION :
			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NOTATION);
			 
			 break;
 	    case Keywords.XS_NUMERIC :
			 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NUMERIC);
			 
			 break;
 	     case Keywords.XS_DATE :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DATE);
 	         
 	         break;
 	     case Keywords.XS_DATETIME : 	         
 	    	 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DATETIME);
 	         
 	    	 break;
 	     case Keywords.XS_DURATION :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DURATION);
 	         
 	         break;
 	     case Keywords.XS_YEAR_MONTH_DURATION :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_YEARMONTH_DURATION);
 	         
 	         break;
 	     case Keywords.XS_DAY_TIME_DURATION :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DAYTIME_DURATION);
 	         
 	         break;
 	     case Keywords.XS_TIME :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_TIME);
 	         
 	         break;
 	     case Keywords.XS_GYEAR_MONTH :
	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GYEAR_MONTH);
	         
	         break;
 	     case Keywords.XS_GYEAR :
	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GYEAR);
	         
	         break;
 	     case Keywords.XS_GMONTH_DAY :
	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GMONTH_DAY);
	         
	         break;
 	     case Keywords.XS_GDAY :
	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GDAY);
	         
	         break;
 	     case Keywords.XS_GMONTH :
	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GMONTH);
	         
	         break;
 	     case Keywords.XS_ANY_URI :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ANY_URI);
 	         
 	         break;
 	     case Keywords.XS_QNAME :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_QNAME);
 	         
 	         break;
 	     case Keywords.XS_ANY_ATOMIC_TYPE :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE);
 	         
 	         break;
 	     case Keywords.XS_UNTYPED_ATOMIC :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNTYPED_ATOMIC);
 	         
 	         break;
 	     case Keywords.XS_UNTYPED :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNTYPED);
 	         
 	         break;
 	     case Keywords.XS_BASE64BINARY :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_BASE64BINARY);
 	        
 	         break;
 	     case Keywords.XS_HEXBINARY :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_HEXBINARY);
 	         
 	         break;
 	     case Keywords.XS_LANGUAGE :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_LANGUAGE);
 	         
 	         break;
 	     case Keywords.XS_NAME :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NAME);
 	         
 	         break;
 	     case Keywords.XS_NCNAME :
 	         xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NCNAME);
 	         
 	         break;
 	     case Keywords.XS_NMTOKEN :
 	    	 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NMTOKEN);
	         
 	    	 break;
 	     case Keywords.XS_ID :
 	    	 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ID);
	         
 	    	 break;
 	     case Keywords.XS_IDREF :
 	    	 xpathSequenceTypeExpr.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_IDREF);
	         
 	    	 break;	        
 	     default :
 	         throw new javax.xml.transform.TransformerException("XPST0051 : An XML schema type '" + m_token + "' is not "
 	                                                                                                                    + "recognized, within the provided sequence "
 	                                                                                                                    + "type expression.", m_sourceLocator);        
 	  }
 	  
 	  nextToken();
 	  
 	  if (!tokenIs(']')) {
 		  if ((m_token != null) && (xpathSequenceTypeExpr.getBuiltInSequenceType() > 0)) {
 			  setSequenceTypeOccurenceIndicator(xpathSequenceTypeExpr, isXPathInlineFunctionParse);
 		  }
 	  }
   }
   
   /**
    * XPath parse for function item sequence type expressions.
    */
   private void xpathParseFunctionItemSequenceType(XPathSequenceTypeExpr xpathSequenceTypeExpr) throws TransformerException {
 	
 	  XPathSequenceTypeFunctionTest sequenceTypeFunctionTest = null;
 	  
 	  if (lookahead('(', 1) && lookahead('*', 2) && lookahead(')', 3)) {
 		  // xdm sequence type FunctionTest with variety AnyFunctionTest
 		  
 		  sequenceTypeFunctionTest = new XPathSequenceTypeFunctionTest();
 		  sequenceTypeFunctionTest.setIsAnyFunctionTest(true);
 		  nextToken();
 		  consumeExpected('(');
 	      consumeExpected('*');
 	      consumeExpected(')');
 	      xpathSequenceTypeExpr.setSequenceTypeFunctionTest(sequenceTypeFunctionTest);
 	  }
 	  else {
 		  // xdm sequence type FunctionTest with variety TypedFunctionTest
 		  
 		  sequenceTypeFunctionTest = new XPathSequenceTypeFunctionTest();
 		  nextToken();
 		  consumeExpected('(');
 		  List<String> typedFunctionTestParamSpecList = new ArrayList<String>();    		  
 		  
 		  if (!lookahead(')', 1)) {
 			 // There's at-least one parameter specification, for TypedFunctionTest
 			  
 			 String typedFunctionTestParamSpec = "";
 			 
 			 while (m_token != null) {
 				if (!(tokenIs(',') || tokenIs(')'))) {
 				   typedFunctionTestParamSpec = typedFunctionTestParamSpec + m_token;
 				   nextToken();
 				}
 				else if (tokenIs(',')) {
 				   if (!StringUtil.isStrHasBalancedParentheses(typedFunctionTestParamSpec, '(', ')')) {
 				      typedFunctionTestParamSpec = typedFunctionTestParamSpec + m_token;
 				      nextToken();
 				   }
 				   else {
 					  if (!"".equals(typedFunctionTestParamSpec)) {
 					     typedFunctionTestParamSpecList.add(typedFunctionTestParamSpec);
 					  }
 					  
 					  typedFunctionTestParamSpec = "";
 					  
 					  if (tokenIs(')')) {
 						 break;  
 					  }
 					  else {
 					     nextToken();
 					  }
 				   }
 				}
 				else if (tokenIs(')')) {
 				   if (lookahead(',', 1) || lookahead(')', 1) || lookahead('*', 1) || 
 						                    lookahead('+', 1) || lookahead('?', 1)) {
 					  typedFunctionTestParamSpec = typedFunctionTestParamSpec + m_token;
 					  nextToken(); 
 				   }
 				   else {
 					  if (!"".equals(typedFunctionTestParamSpec)) {
 					     typedFunctionTestParamSpecList.add(typedFunctionTestParamSpec);
 					  }
 					  
 	 				  typedFunctionTestParamSpec = "";
 	 				  
 	 				  if (tokenIs(')')) {
 					     break;  
 				      }
 				      else {
 				         nextToken();
 				      }
 				   }
 				}
 			 }
 		  }
 		  
 		  sequenceTypeFunctionTest.setTypedFunctionTestParamSpecList(typedFunctionTestParamSpecList);
 		  
 		  consumeExpected(')');
 		  consumeExpected(Keywords.AS);
 		  
 		  String typedFunctionTestReturnType = "";
 		  
 		  if (m_op_group_parse) {
 			  while (m_token != null && !(lookahead(null, 1) || lookahead(null, 2))) {
 				  typedFunctionTestReturnType = typedFunctionTestReturnType + m_token; 			    
 				  nextToken();
 			  }

 			  if (!(tokenIs(XPathSequenceTypeSupport.Q_MARK) || tokenIs(XPathSequenceTypeSupport.STAR) 
 					                                         || tokenIs(XPathSequenceTypeSupport.PLUS))) {
 				  consumeExpected(')'); 
 			  } 			  
 		  }
 		  else {
 			  while (m_token != null) {
 				  typedFunctionTestReturnType = typedFunctionTestReturnType + m_token;
 				  nextToken();
 			  } 			  
 		  }
 		  
 		  if (!"".equals(typedFunctionTestReturnType)) {
 			 sequenceTypeFunctionTest.setTypedFunctionTestReturnType(typedFunctionTestReturnType);  
 		  }
 		  
 		  xpathSequenceTypeExpr.setSequenceTypeFunctionTest(sequenceTypeFunctionTest);
 	  }	  
   }

   /**
    * XPath parse for map sequence type expressions.
    */
   private void xpathParseXdmMapSequenceType(XPathSequenceTypeExpr xpathSequenceTypeExpr, boolean isNested) throws TransformerException {
 	  
 	  XPathSequenceTypeMapTest sequenceTypeMapTest = null;
 	  
 	  if (lookahead('(', 1) && lookahead('*', 2) && lookahead(')', 3)) {
 		  // xdm sequence type MapTest with variety AnyMapTest
 		  
 		  sequenceTypeMapTest = new XPathSequenceTypeMapTest();
 		  sequenceTypeMapTest.setIsAnyMapTest(true);
 		  
 		  nextToken();
 		  
 		  consumeExpected('(');
 	      consumeExpected('*');
 	      consumeExpected(')');
 	      
 	      xpathSequenceTypeExpr.setSequenceTypeMapTest(sequenceTypeMapTest);
 	  }
 	  else {
 		  // xdm sequence type MapTest with variety TypedMapTest
 		  
 		  sequenceTypeMapTest = new XPathSequenceTypeMapTest();
 		  
 		  nextToken();
 		  consumeExpected('(');
 		  
 		  XPathSequenceType keySequenceTypeData = new XPathSequenceType();    		  
 		  XPathSequenceType valueSequenceTypeData = new XPathSequenceType();
 		  
 		  while ((m_token != null) && !tokenIs(',')) {
 			 if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI) || tokenIs("xs")) { 				 
 				nextToken();
 				consumeExpected(':');
 			    
 			    populateXdmSequenceTypeData(keySequenceTypeData); 			 
 			    
 			    nextToken();
 		     }
 		  }
 		  
 		  consumeExpected(',');
 		  
 		  while ((m_token != null) && !tokenIs(')')) {
 			  if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI)) {
 				  consumeExpected(XMLConstants.W3C_XML_SCHEMA_NS_URI);
 				  consumeExpected(':');
 				  
 				  populateXdmSequenceTypeData(valueSequenceTypeData);    	             	         
 				  
 				  nextToken();
 				  
 				  if (tokenIs(XPathSequenceTypeSupport.Q_MARK)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE); 					 
					  consumeExpected(XPathSequenceTypeSupport.Q_MARK);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.STAR)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.STAR);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.PLUS)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.PLUS);
				  }
 				  
 				  consumeExpected(')');
 			  }
 			  else if (tokenIs(Keywords.MAP)) {
 				  XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();  
 				  
 				  xpathParseXdmMapSequenceType(xpathSequenceTypeExpr2, true);
 				  
 				  XPathSequenceTypeMapTest seqTypeMapTest2 = xpathSequenceTypeExpr2.getSequenceTypeMapTest();
 				  
 				  valueSequenceTypeData.setSequenceTypeMapTest(seqTypeMapTest2);
 			  }
 			  else if (tokenIs(Keywords.ARRAY)) {
 				  XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();  
 				  
 				  xpathParseXdmArraySequenceType(xpathSequenceTypeExpr2, true);
 				  
 				  XPathSequenceTypeArrayTest seqTypeArrayTest2 = xpathSequenceTypeExpr2.getSequenceTypeArrayTest();
 				  
 				  valueSequenceTypeData.setSequenceTypeArrayTest(seqTypeArrayTest2);
 			  }
 			  else if (tokenIs(Keywords.ITEM_TYPE_STRING)) {
 				  nextToken();
 				  
 				  XPathSequenceTypeKindTest sequenceTypeKindTest = new XPathSequenceTypeKindTest();
 				  
 				  sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.ITEM_KIND); 				   				   				  
 				  
 				  valueSequenceTypeData.setSequenceTypeKindTest(sequenceTypeKindTest);
 				  
 				  consumeExpected('(');
				  consumeExpected(')');
				  
				  if (tokenIs(XPathSequenceTypeSupport.Q_MARK)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE); 					 
					  consumeExpected(XPathSequenceTypeSupport.Q_MARK);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.STAR)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.STAR);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.PLUS)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.PLUS);
				  }
 			  }
 			  else if (tokenIs(Keywords.NODETYPE_ELEMENT_STRING)) {
				  nextToken();
				  
				  XPathSequenceTypeKindTest sequenceTypeKindTest = new XPathSequenceTypeKindTest();
				  
				  sequenceTypeKindTest.setKindVal(XPathSequenceTypeSupport.ELEMENT_KIND); 				   				   				  
				  
				  valueSequenceTypeData.setSequenceTypeKindTest(sequenceTypeKindTest);
				  
				  consumeExpected('(');
				  consumeExpected(')');
				  
				  if (tokenIs(XPathSequenceTypeSupport.Q_MARK)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE); 					 
					  consumeExpected(XPathSequenceTypeSupport.Q_MARK);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.STAR)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.STAR);
				  }
				  else if (tokenIs(XPathSequenceTypeSupport.PLUS)) {
					  valueSequenceTypeData.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY); 					 
					  consumeExpected(XPathSequenceTypeSupport.PLUS);
				  }
			  }
 			  else {
 				  break;
 			  }
 		  }
 		  
 		  if (isNested) {
 		      consumeExpected(')');  
 	      } 		  		  
 		
 		  sequenceTypeMapTest.setKeySequenceTypeData(keySequenceTypeData);
 		  sequenceTypeMapTest.setValueSequenceTypeData(valueSequenceTypeData);
 		  
 		  xpathSequenceTypeExpr.setSequenceTypeMapTest(sequenceTypeMapTest);
 	   }
   }
   
   /**
    * XPath parse for array sequence type expressions.
    */
   private void xpathParseXdmArraySequenceType(XPathSequenceTypeExpr xpathSequenceTypeExpr, boolean isNested) 
		                                                                                                    throws TransformerException {
 	  
 	  XPathSequenceTypeArrayTest sequenceTypeArrayTest = null;
 	  
 	  if (lookahead('(', 1) && lookahead('*', 2) && lookahead(')', 3)) {
 		  // xdm sequence type ArrayTest with variety AnyArrayTest
 		  
 		  sequenceTypeArrayTest = new XPathSequenceTypeArrayTest();
 		  sequenceTypeArrayTest.setIsAnyArrayTest(true);
 		  nextToken();
 		  consumeExpected('(');
 	      consumeExpected('*');
 	      consumeExpected(')');
 	      xpathSequenceTypeExpr.setSequenceTypeArrayTest(sequenceTypeArrayTest);
 	  }
 	  else {
 		  // xdm sequence type ArrayTest with variety TypedArrayTest
 		  
 		  sequenceTypeArrayTest = new XPathSequenceTypeArrayTest();
 		  nextToken();
 		  consumeExpected('(');
 		  
 		  XPathSequenceType arrayItemSequenceType = new XPathSequenceType();
 		  
 		  while ((m_token != null) && !tokenIs(')')) {
 			 if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI)) {
 			    consumeExpected(XMLConstants.W3C_XML_SCHEMA_NS_URI);
 			    consumeExpected(':'); 			     			    
 			    
 			    if (lookahead(XPathSequenceTypeSupport.Q_MARK, 1)) {
 			    	populateXdmSequenceTypeData(arrayItemSequenceType); 			    	
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE);
 			    	nextToken();
 			    	nextToken();
 			    }
 			    else if (lookahead(XPathSequenceTypeSupport.STAR, 1)) {
 			    	populateXdmSequenceTypeData(arrayItemSequenceType);
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY);
 			    	nextToken();
 			    	nextToken();
 			    }
 			    else if (lookahead(XPathSequenceTypeSupport.PLUS, 1)) {
 			    	populateXdmSequenceTypeData(arrayItemSequenceType);
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY);
 			    	nextToken();
 			    	nextToken();
 			    }
 			    else {
 			    	populateXdmSequenceTypeData(arrayItemSequenceType);
 			    	nextToken();
 			    }
 		     }
 			 else if (tokenIs(Keywords.MAP)) {
 				XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();  
				xpathParseXdmMapSequenceType(xpathSequenceTypeExpr2, true);
				XPathSequenceTypeMapTest seqTypeMapTest = xpathSequenceTypeExpr2.getSequenceTypeMapTest();
				arrayItemSequenceType.setSequenceTypeMapTest(seqTypeMapTest);
 			 }
 			 else if (tokenIs(Keywords.ARRAY)) {
 				XPathSequenceTypeExpr xpathSequenceTypeExpr2 = new XPathSequenceTypeExpr();  
				xpathParseXdmArraySequenceType(xpathSequenceTypeExpr2, true);
				XPathSequenceTypeArrayTest seqTypeArrTest = xpathSequenceTypeExpr2.getSequenceTypeArrayTest();
				arrayItemSequenceType.setSequenceTypeArrayTest(seqTypeArrTest);
 			 }
 			 else if (tokenIs(Keywords.ITEM_TYPE_STRING)) {
 				nextToken();
 				XPathSequenceTypeKindTest seqTypeKindTest = new XPathSequenceTypeKindTest();
 				seqTypeKindTest.setKindVal(XPathSequenceTypeSupport.ITEM_KIND);
 				arrayItemSequenceType.setSequenceTypeKindTest(seqTypeKindTest);
 				consumeExpected('(');
 				consumeExpected(')');
 				
 				if (tokenIs(XPathSequenceTypeSupport.Q_MARK)) { 			    	
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE);
 			    	nextToken();
 			    }
 			    else if (tokenIs(XPathSequenceTypeSupport.STAR)) {
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY);
 			    	nextToken();
 			    }
 			    else if (tokenIs(XPathSequenceTypeSupport.PLUS)) {
 			    	arrayItemSequenceType.setItemTypeOccurrenceIndicator(XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY);
 			    	nextToken();
 			    }
 			 }
 		  }
 		  
 		  if (!tokenIs(null)) {
 		     consumeExpected(')');
 		  }
 		  
 		  sequenceTypeArrayTest.setArrayItemTypeInfo(arrayItemSequenceType);  	    	  
 		  xpathSequenceTypeExpr.setSequenceTypeArrayTest(sequenceTypeArrayTest); 
 	  }
   }

   /**
    * Method definition, to support XPath parse for map and array sequence
    * type expressions.
    */
   private void populateXdmSequenceTypeData(XPathSequenceType seqTypeData) throws TransformerException {
 	  
 	 switch (m_token) {
 	    case Keywords.FUNC_BOOLEAN_STRING :
 	        seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.BOOLEAN);
 	        
 	        break;
 	    case Keywords.XS_STRING :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.STRING);
 	        
 	    	break; 
 	    case Keywords.XS_NORMALIZED_STRING :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NORMALIZED_STRING);
 	        
 	    	break;
 	    case Keywords.XS_TOKEN :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_TOKEN);
 	        
 	    	break;
 	    case Keywords.XS_DECIMAL :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DECIMAL);
 	        
 	    	break; 
 	    case Keywords.XS_FLOAT :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_FLOAT);
 	        
 	    	break; 
 	    case Keywords.XS_DOUBLE :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DOUBLE);
 	        
 	    	break;
 	    case Keywords.XS_INTEGER :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_INTEGER);
 	        
 	    	break;
 	    case Keywords.XS_NON_POSITIVE_INTEGER :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NON_POSITIVE_INTEGER);
 	        
 	    	break;
 	    case Keywords.XS_NEGATIVE_INTEGER :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NEGATIVE_INTEGER);
 	        
 	    	break;
 	    case Keywords.XS_NON_NEGATIVE_INTEGER :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NON_NEGATIVE_INTEGER);
 	        
 	    	break;
 	    case Keywords.XS_POSITIVE_INTEGER :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_POSITIVE_INTEGER);
 	        
 	    	break;
 	    case Keywords.XS_LONG :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_LONG);
 	        
 	    	break; 
 	    case Keywords.XS_INT :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_INT);
 	        
 	    	break;
 	    case Keywords.XS_SHORT :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_SHORT);
 	        
 	    	break;
 	    case Keywords.XS_BYTE :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_BYTE);
 	        
 	    	break;
 	    case Keywords.XS_UNSIGNED_LONG :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_LONG);
 	        
 	    	break;
 	    case Keywords.XS_UNSIGNED_INT :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_INT);
 	        
 	    	break;
 	    case Keywords.XS_UNSIGNED_SHORT :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_SHORT);
 	        
 	    	break;
 	    case Keywords.XS_UNSIGNED_BYTE :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNSIGNED_BYTE);
 	        
 	    	break;
 	   case Keywords.XS_NOTATION :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NOTATION);
	        
	    	break;
 	   case Keywords.XS_NUMERIC :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NUMERIC);
	        
	    	break;
 	    case Keywords.XS_DATE :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DATE);
 	        
 	    	break;
 	    case Keywords.XS_DATETIME :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DATETIME);
 	        
 	    	break;
 	    case Keywords.XS_DURATION :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DURATION);
 	        
 	    	break;
 	    case Keywords.XS_YEAR_MONTH_DURATION :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_YEARMONTH_DURATION);
 	        
 	    	break;
 	    case Keywords.XS_DAY_TIME_DURATION :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_DAYTIME_DURATION);
 	        
 	    	break;
 	    case Keywords.XS_TIME :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_TIME);
 	        
 	    	break;
 	    case Keywords.XS_GYEAR_MONTH :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GYEAR_MONTH);
	        
	    	break;
 	    case Keywords.XS_GYEAR :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GYEAR);
	        
	    	break;
 	    case Keywords.XS_GMONTH_DAY :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GMONTH_DAY);
	        
	    	break;
 	    case Keywords.XS_GDAY :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GDAY);
	         
 	    	break;
	    case Keywords.XS_GMONTH :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_GMONTH);
	         
	    	break;
 	    case Keywords.XS_ANY_URI :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ANY_URI);
 	        
 	    	break;
 	    case Keywords.XS_QNAME :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_QNAME);
 	        
 	    	break;
 	    case Keywords.XS_ANY_ATOMIC_TYPE :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE);
 	        
 	    	break;
 	    case Keywords.XS_UNTYPED_ATOMIC :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNTYPED_ATOMIC);
 	        
 	    	break;
 	    case Keywords.XS_UNTYPED :
 	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_UNTYPED);
 	        
 	    	break;
 	    case Keywords.XS_BASE64BINARY :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_BASE64BINARY);
	        
	    	break;
 	    case Keywords.XS_HEXBINARY :
	    	seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_HEXBINARY);
	        
	    	break;
 	    case Keywords.XS_LANGUAGE :
 		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_LANGUAGE);
	        
 		    break;
 	    case Keywords.XS_NAME :
 		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NAME);
	        
 		    break;
 	    case Keywords.XS_NCNAME :
		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NCNAME);
	        
		    break;
 	    case Keywords.XS_NMTOKEN :
		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_NMTOKEN);
	        
		    break;
 	    case Keywords.XS_ID :
		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_ID);
	        
		    break;
 	    case Keywords.XS_IDREF :
		    seqTypeData.setBuiltInSequenceType(XPathSequenceTypeSupport.XS_IDREF);
	        
		    break;	        
 	    default :
 	        throw new javax.xml.transform.TransformerException("XPST0051 : An XML Schema type '" + m_token + "' is not "
 	                                                                                                + "recognized, within the provided sequence "
 	                                                                                                + "type expression.", m_sourceLocator);        
       }
   }
   
   /**
    * Class definition, to save information for a specific XPath 
    * parse position corresponding to the token queue. This helps
    * with resuming XPath parse from a previous position, as stored
    * within an object instance of this class.
    * 
    * This class is used together with the method, 
    * restoreTokenQueueXPathParsePos(..).
    */
   private class TokenQueuePosition {
	  
	  /**
	   * The position of the token within a token queue.
	   * 
	   * The first token within token queue, has queueMark 
	   * value 1, the next one 2 etc. 
	   */
	  private int queueMark;
	  
	  /**
	   * Token string value's first character.
	   */
	  private char tokenChar;
	  
	  /**
	   * String value for the token.
	   */
	  private String token;
	  
	  /**
	   * Class constructor.
	   */
	  public TokenQueuePosition(int queueMark, char tokenChar, String token) {
		 this.queueMark = queueMark;
		 this.tokenChar = tokenChar;
		 this.token = token;
	  }

	  public int getQueueMark() {
		 return queueMark;
	  }

	  public void setQueueMark(int queueMark) {
		 this.queueMark = queueMark;
	  }

	  public char getTokenChar() {
		 return tokenChar;
	  }

	  public void setTokenChar(char tokenChar) {
		 this.tokenChar = tokenChar;
	  }

	  public String getToken() {
		 return token;
	  }

	  public void setToken(String token) {
		 this.token = token;
	  }
   }

   public XPathExprFunctionSuffix getXPathExprFunctionSuffix() {
	   return m_xpathExprFunctionSuffix;
   }

   public void setXPathExprFunctionSuffix(XPathExprFunctionSuffix xpathExprFunctionSuffix) {
	   this.m_xpathExprFunctionSuffix = xpathExprFunctionSuffix;
   }
   
   /**
    * Method definition, to check whether the supplied XPath string 
    * value has an XPath axis name prefix.
    * 
    * @param xpathStr			The supplied, string value
    * @return					Boolean value true, if the supplied string 
    *                           value has an XPath axis name prefix, otherwise
    *                           false.
    */
   public static boolean isStrHasXPathAxisNamePrefix(String xpathStr) {
	   
	   boolean result = false;

	   int idx = xpathStr.indexOf("::");
	   
	   if (idx != -1) {
		   String xpathAxisStrValue = xpathStr.substring(0, idx);
		   
		   switch (xpathAxisStrValue) {
		   case Keywords.FROM_ANCESTORS_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_ANCESTORS_OR_SELF_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_ATTRIBUTES_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_CHILDREN_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_DESCENDANTS_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_DESCENDANTS_OR_SELF_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_FOLLOWING_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_FOLLOWING_SIBLINGS_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_PARENT_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_PRECEDING_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_PRECEDING_SIBLINGS_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_SELF_STRING:
			   result = true;
			   
			   break;
		   case Keywords.FROM_NAMESPACE_STRING:
			   result = true;
			   
			   break;
		   default:	   
			   // no op
		   }
	   }

	   return result;	   
   }
   
   /**
    * Method definition, to check whether there's an XPath built-in 
    * node pattern like node(), doument-node(), text(), comment(), 
    * processing-instruction(..), attribute(..) as a suffix for XPath 
    * expression string. XPath node checks for these patterns with 
    * predicate as suffix are also done.
    */
   private boolean isXPathPatternExcludeTrailingNodeFunctions() {
	   
	  boolean result = false;
	  
	  String currXPathPattern = m_ops.m_currentPattern;
	  
	  java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(".*node\\s*\\(\\s*\\)");
	  boolean xpathNodePattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  pattern = java.util.regex.Pattern.compile(".*document\\-node\\s*\\(\\s*\\)");
	  boolean xpathDocNodePattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  pattern = java.util.regex.Pattern.compile(".*text\\s*\\(\\s*\\)");
	  boolean xpathTextNodePattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  pattern = java.util.regex.Pattern.compile(".*comment\\s*\\(\\s*\\)");
	  boolean xpathCommentNodePattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  pattern = java.util.regex.Pattern.compile(".*processing\\-instruction\\s*\\(.*\\)");
	  boolean xpathPiPattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  pattern = java.util.regex.Pattern.compile(".*attribute\\s*\\(.*\\)");
	  boolean xpathAttributePattern1 = (pattern.matcher(currXPathPattern)).matches();
	  
	  if (xpathNodePattern1 || xpathDocNodePattern1 || xpathTextNodePattern1 || xpathCommentNodePattern1 
			                                                                 || xpathPiPattern1 || xpathAttributePattern1) {
		  result = true; 
	  }
	  else {
		  String[] strArr = currXPathPattern.split("node\\s*\\(\\s*\\)[\\s]*[\\|][\\s]*");
		  
		  if (strArr.length > 1) {
			 result = true; 
		  }
		  
		  if (!result) {
			 strArr = currXPathPattern.split("comment\\s*\\(\\s*\\)\\[.*\\]");
			 
			 if (strArr.length > 1) {
				result = true; 
			 }
		  }
	  }
	  
	  return result;
   }
   
   /**
    * Check whether the token string is one of the node combining tokens.
    */
   private boolean isTokenNodeCombining(String tokenStr) {
	   
 	  boolean result = false;	  
 	  
 	  if (tokenStr != null) {
 		  if (((tokenStr.equals("|") && !tokenStr.equals(Keywords.STR_CONCAT)) || tokenStr.equals(Keywords.UNION))
 				  										                       || tokenStr.equals(Keywords.INTERSECT)
 				  										                       || tokenStr.equals(Keywords.EXCEPT)) {
 			  result = true; 
 		  }
 	  }
 	  
 	  return result;
   }
   
   /**
    * XPath parse for literal sequence constructor, which is an 
    * rhs operand of XPath binary operators like +, -, *, div,
    * idiv, mod, quo.
    */
   private int xpathParseSequenceFirstOperand(int addPos, int opCode) throws TransformerException {
	   
 	  int result = 0;
 	  
 	  TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
 	  
 	  m_isSequenceOperand = true;
 	  
 	  if (lookahead(')', 1)) {
 		 // An XPath operator second argument is literal empty sequence
 		 
 		 xpathParseArgumentEmptySequence(addPos);
 	  }
 	  else {
 	     Expr();
 	  }
 	  
 	  if (!m_isSequenceOperand) {
 		  // The method Expr() has set variable m_isSequenceOperand to false
 		  
 		  restoreTokenQueueXPathParsePos(prevTokenQueuePos);

 		  int opPlusLeftHandLen = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - addPos;

 		  if ((opCode == OpCodes.OP_PLUS) || (opCode == OpCodes.OP_MINUS)) {
 		     result = AdditiveExpr(addPos);
 		  }
 		  else {
 			 result = MultiplicativeExpr(addPos);
 		  }

 		  m_ops.setOp(addPos + XPathOpMap.MAPINDEX_LENGTH, 
 			m_ops.getOp(addPos + opPlusLeftHandLen + 1) + opPlusLeftHandLen);
 		  result += 2;
 	  }
 	  else {
 		  m_isSequenceOperand = false;
 	  }
 	  
 	  return result;
   }

    /**
    * XPath parse for named function reference with function reference 
    * name being namespace qualified.
    * 
    * @param opPos
    * @throws TransformerException
    */
	private void xpathParseNamedFuncRefNsQual(int opPos) throws TransformerException {

		if (tokenIs(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI) || tokenIs(XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI) ||
																	    tokenIs(XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI) || 
					                                                    tokenIs(XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI)) {
			String funcNamespaceUri = m_token;
			String nextTokenToAnalyze = getTokenRelative(1);
			
			TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
			
			if ((nextTokenToAnalyze != null) && (nextTokenToAnalyze.contains("#")) 
											 && xslFunctionService.isFuncArityWellFormed(nextTokenToAnalyze)) {				
				if (lookahead('(', 3)) {
					// An XPath 3.1 function call like, prefix:local_name#arity(..)
					
					ObjectVector tokenQueue = m_ops.m_tokenQueue;
					String str1 = (tokenQueue.elementAt(m_queueMark + 1)).toString();
					int idx = str1.indexOf('#');
					String funcLocalName = str1.substring(0, idx);
					int funcTok = getFunctionToken(funcLocalName, funcNamespaceUri);
					
					if (funcTok >= 0) {
						FunctionTable funcTable = new FunctionTable();
						Function function = funcTable.getFunction(funcTok);
						Short[] arityArr = function.getArity();							
						boolean arityOk = false;
						short runTimeArity = Short.valueOf(str1.substring(idx + 1));
						
						if (arityArr != null) {										
							for (int idx2 = 0; idx2 < arityArr.length; idx2++) {
								short definedArity = arityArr[idx2];
								
								if (runTimeArity == definedArity) {
									arityOk = true;

									break;
								}
							}
						}
						else {
							int minArity = function.getMinArity();
							int maxArity = function.getMaxArity();
							
							if ((runTimeArity >= minArity) && (runTimeArity <= maxArity)) {
								arityOk = true;
							}
						}
						
						if (arityOk) {
							tokenQueue.setElementAt(funcLocalName, m_queueMark + 1);
							
							FunctionCall();
						}
						else {						
							String funcQualName = "Q{" + funcNamespaceUri + "}" + str1;							
							error(XPATHErrorResources.ER_FUNCTION_TOKEN_NOT_FOUND2, new Object[]{ funcQualName });
						}
					}
					else {
					    String funcQualName = "Q{" + funcNamespaceUri + "}" + str1;						
					    error(XPATHErrorResources.ER_FUNCTION_TOKEN_NOT_FOUND2, new Object[]{ funcQualName });
					}
				}
				else {
					nextToken();
					consumeExpected(':');

					String funcName = m_token.substring(0, m_token.indexOf('#'));
					String namedFuncRef = m_token;										
					nextToken();

					insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NAMED_FUNCTION_REFERENCE);

					m_xpathNamedFunctionReference = new XPath3NamedFunctionReference();
					m_xpathNamedFunctionReference.setFuncLocalName(funcName);
					m_xpathNamedFunctionReference.setFuncNamespace(funcNamespaceUri);									
					String funcArityStr = namedFuncRef.substring(namedFuncRef.indexOf('#') + 1);				
					
					if ((Keywords.FUNC_CONCAT_STRING).equals(funcName)) {
						m_xpathNamedFunctionReference.setFnConcatRuntimeArity(Integer.valueOf(funcArityStr));
					}
					else {
						m_xpathNamedFunctionReference.setRuntimeArity(Short.valueOf(funcArityStr));
					}

					m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
							                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
				}
			}
			else {
				restoreTokenQueueXPathParsePos(prevTokenQueuePos);

				ExprSingle();
			}
		}
		else if (tokenIs(XMLConstants.W3C_XML_SCHEMA_NS_URI)) {
			String funcNamespaceUri = m_token;
			String nextTokenToAnalyze = getTokenRelative(1);
			
			TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
			
			if ((nextTokenToAnalyze != null) && (nextTokenToAnalyze.contains("#")) 
											 && xslFunctionService.isFuncArityWellFormed(nextTokenToAnalyze)) {
				nextToken();
				consumeExpected(':');
				String funcName = m_token.substring(0, m_token.indexOf('#'));
				String namedFuncRef = m_token;										
				nextToken();
				
				insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NAMED_FUNCTION_REFERENCE);

				m_xpathNamedFunctionReference = new XPath3NamedFunctionReference();
				m_xpathNamedFunctionReference.setFuncLocalName(funcName);
				m_xpathNamedFunctionReference.setFuncNamespace(funcNamespaceUri);					
				String funcArityStr = namedFuncRef.substring(namedFuncRef.indexOf('#') + 1);
				
				if ((Keywords.FUNC_CONCAT_STRING).equals(funcName)) {
					m_xpathNamedFunctionReference.setFnConcatRuntimeArity(Integer.valueOf(funcArityStr));
				}
				else {
					m_xpathNamedFunctionReference.setRuntimeArity(Short.valueOf(funcArityStr));
				}

				m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
						                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);				
			}
			else {
				restoreTokenQueueXPathParsePos(prevTokenQueuePos);

				ExprSingle();
			}
		}
		else if (lookahead(':', 1)) {
			TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);
			
			StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot;
			String funcNamespaceUri = m_token;			
			nextToken();
			consumeExpected(':');
			
			try {
				int hashIdx = m_token.indexOf('#');
				String funcName = m_token.substring(0, hashIdx);
				int arity = Integer.valueOf(m_token.substring(hashIdx + 1));								
				
				org.apache.xml.utils.QName funcNameToken = new org.apache.xml.utils.QName(funcNamespaceUri, funcName); 
				ElemFunction elemFunction = stylesheetRoot.getXslFunction(funcNameToken, arity);
				
				if (elemFunction != null) {
					String namedFuncRef = m_token;										
					nextToken();	
					
					insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NAMED_FUNCTION_REFERENCE);

					m_xpathNamedFunctionReference = new XPath3NamedFunctionReference();
					m_xpathNamedFunctionReference.setFuncLocalName(funcName);
					m_xpathNamedFunctionReference.setFuncNamespace(funcNamespaceUri);					
					String funcArityStr = namedFuncRef.substring(namedFuncRef.indexOf('#') + 1);
					
					if ((Keywords.FUNC_CONCAT_STRING).equals(funcName)) {
						m_xpathNamedFunctionReference.setFnConcatRuntimeArity(Integer.valueOf(funcArityStr));
					}
					else {
						m_xpathNamedFunctionReference.setRuntimeArity(Short.valueOf(funcArityStr));
					}

					m_xpathNamedFunctionReference.setXslStylesheetFunction(elemFunction, stylesheetRoot);										 

					m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
														        m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

				}
				else {
					error("XPath parse for named function reference failed. XSL stylesheet expected an existing user "
																											+ "defined stylesheet function at "
																											+ "this stylesheet location.", new Object[]{});
				}
			}
			catch (Exception ex) {
			   restoreTokenQueueXPathParsePos(prevTokenQueuePos);
			   
			   ExprSingle();
			}
		}
		else {
			ExprSingle();
		}
	}
	
	/**
	 * XPath parse for named function reference with function reference 
	 * name not being namespace qualified.
	 * 
	 * @param opPos
	 * @throws TransformerException
	 */
	private void xpathParseNamedFuncRefWithoutNsQual(int opPos) throws TransformerException {

		TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);

		String funcLocalName = m_token.substring(0, m_token.indexOf('#'));
		
		if (lookahead('(', 1)) {
			// An XPath 3.1 function call like, local_name#arity(..)
			
			ObjectVector tokenQueue = m_ops.m_tokenQueue;
			String str1 = (tokenQueue.elementAt(m_queueMark - 1)).toString();
			
			int idx = str1.indexOf('#');
			
			int funcTok = getFunctionToken(funcLocalName, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);
			
			if (funcTok >= 0) {				
				FunctionTable funcTable = new FunctionTable();
				Function function = funcTable.getFunction(funcTok);
				Short[] arityArr = function.getArity();							
				boolean arityOk = false;
				short runTimeArity = Short.valueOf(str1.substring(idx + 1));
				
				if (arityArr != null) {										
					for (int idx2 = 0; idx2 < arityArr.length; idx2++) {
						short definedArity = arityArr[idx2];
						
						if (runTimeArity == definedArity) {
							arityOk = true;

							break;
						}
					}
				}
				else {
					int minArity = function.getMinArity();
					int maxArity = function.getMaxArity();
					
					if ((runTimeArity >= minArity) && (runTimeArity <= maxArity)) {
						arityOk = true;
					}
				}
				
				if (arityOk) {
					tokenQueue.setElementAt(funcLocalName, m_queueMark - 1);					
					
					m_token = funcLocalName;
					m_tokenChar = funcLocalName.charAt(0); 

					FunctionCall();
				}
				else {						
					String funcQualName = "Q{" + XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI + "}" + str1;					
					error(XPATHErrorResources.ER_FUNCTION_TOKEN_NOT_FOUND2, new Object[]{ funcQualName });
				}
			}
			else {
			    String funcQualName = "Q{" + XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI + "}" + str1;				
			    error(XPATHErrorResources.ER_FUNCTION_TOKEN_NOT_FOUND2, new Object[]{ funcQualName });
			}
		}
		else {
			int funcTok = getFunctionToken(funcLocalName, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);						
			
			if (funcTok >= 0) {
				if (lookahead(Keywords.XPATH_ARROW_OP, 1)) {
					String namedFuncRef = m_token;					
					
					nextToken();

					insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_ARROW);
					
					consumeExpected(Keywords.XPATH_ARROW_OP);
					
					appendOp(2, OpCodes.XPath3OpCodes.OP_NAMED_FUNCTION_REFERENCE);

					m_xpathNamedFunctionReference = new XPath3NamedFunctionReference();
					m_xpathNamedFunctionReference.setFuncLocalName(funcLocalName);
					m_xpathNamedFunctionReference.setFuncNamespace(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);			
					
					String funcArityStr = namedFuncRef.substring(namedFuncRef.indexOf('#') + 1);

					if ((Keywords.FUNC_CONCAT_STRING).equals(funcLocalName)) {
						m_xpathNamedFunctionReference.setFnConcatRuntimeArity(Integer.valueOf(funcArityStr));
					}
					else {
						m_xpathNamedFunctionReference.setRuntimeArity(Short.valueOf(funcArityStr));
					}
					
					FunctionCall();

					if (m_token != null) {
						m_arrowOpRemainingXPathExprStr = "";  
					}

					while (m_token != null) {
						m_arrowOpRemainingXPathExprStr += m_token;
						
						nextToken();
					}
				}
				else {
					String namedFuncRef = m_token;
					
					nextToken();

					insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_NAMED_FUNCTION_REFERENCE);

					m_xpathNamedFunctionReference = new XPath3NamedFunctionReference();
					m_xpathNamedFunctionReference.setFuncLocalName(funcLocalName);
					m_xpathNamedFunctionReference.setFuncNamespace(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);			
					
					String funcArityStr = namedFuncRef.substring(namedFuncRef.indexOf('#') + 1);

					if ((Keywords.FUNC_CONCAT_STRING).equals(funcLocalName)) {
						m_xpathNamedFunctionReference.setFnConcatRuntimeArity(Integer.valueOf(funcArityStr));
					}
					else {
						m_xpathNamedFunctionReference.setRuntimeArity(Short.valueOf(funcArityStr));
					}	
				}															

				m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
						                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
			}
			else {
				restoreTokenQueueXPathParsePos(prevTokenQueuePos);

				ExprSingle();
			}
		}
	}
	
	/**
	  * Method definition to mutate XPathDynamicFunctionCall object reference,
	  * to handle XPath parse for expressions like $func1(args)(2,3) i.e,
	  * an XPath dynamic function call reference returning a function item
	  * which is subsequence called with function call arguments.
	  * 
	  * @param argList						   A list of XPath string values for the 
	  *                                        argument of the left most XPath dynamic 
	  *                                        function call.
	  * @param xpathDynamicFunctionCall        An XPathDynamicFunctionCall object reference
	  *                                        that needs to be mutated with further information.
	  */
	private void mutateXPathDynamicFuncCallReference(XPathDynamicFunctionCall xpathDynamicFunctionCall, 
			                                         List<String> argList) {
		   
		  List<String> argListBackup = new ArrayList<String>();

		  for (int idx = 0; idx < argList.size(); idx++) {
			  String str1 = argList.get(idx);
			  argListBackup.add(str1);
		  }

		  int noOfArgs = argList.size();
		  String lastArgStr = argList.get(noOfArgs - 1);                     

		  int idx1 = lastArgStr.lastIndexOf(')');       
		  
		  if (idx1 > -1) {
			  boolean isExceptionOccured = false;
			  
			  try {
				  String lastArgEffectiveStr = lastArgStr.substring(0, idx1);
				  argList.set(noOfArgs - 1, lastArgEffectiveStr);
				  ObjectVector tokenQueue = m_ops.getTokenQueue();
				  int tokenQueueSize = tokenQueue.size();
				  String lastTokenStr = (tokenQueue.elementAt(tokenQueueSize - 1)).toString();
				  
				  if (")".equals(lastTokenStr)) {
					  char c1 = lastArgStr.charAt(idx1 + 1);
					  
					  if (c1 == '(') {
						  String trailingInfoStr = lastArgStr.substring(idx1 + 2);
						  String[] trailingInfoStrParts = trailingInfoStr.split(",");
						  List<String> list1 = Arrays.asList(trailingInfoStrParts);
						  xpathDynamicFunctionCall.setTrailingArgList(list1);
					  }
				  }
			  }
			  catch (StringIndexOutOfBoundsException ex) {
				  isExceptionOccured = true;
			  }

			  if (isExceptionOccured) {
				  xpathDynamicFunctionCall.setArgList(argListBackup);
				  xpathDynamicFunctionCall.setTrailingArgList(null);
			  }
			  else {
				  String str1 = argList.get(noOfArgs - 1);
				  int count1 = 0;
				  int count2 = 0;
				  
				  for (int idx = 0; idx < str1.length(); idx++) {
					  if (str1.charAt(idx) == '(') {
						  count1++; 
					  }
					  else if (str1.charAt(idx) == ')') {
						  count2++; 
					  }
				  }

				  if (count1 != count2) {
					  xpathDynamicFunctionCall.setArgList(argListBackup);
					  xpathDynamicFunctionCall.setTrailingArgList(null); 
				  }
			  }
		  }
	}
	
	/**
     * Method definition, to get XSL attribute xpath-default-namespace's effective
     * value for the current XPath expression evaluation, by searching information
     * on an XSL current node and if not found their then information within the
     * ancestor nodes upto StylesheetRoot object.
     * 
     * The search for effective value of attribute xpath-default-namespace completes
     * at the nearest XSL parent node where a non-null value of xpath-default-namespace 
     * is found.  
     * 
     * @param xpathExprXslParentNode			    An XSL supplied non-expression parent node of
     *                                              the XPath expression.
     * @return										An attribute xpath-default-namespace's effective 
     *                                              value for XPath expression.
     */
    public static String getXPathDefaultNamespace(ElemTemplateElement xpathExprXslParentNode) {

    	String result = null;

    	if (xpathExprXslParentNode instanceof StylesheetRoot) {
    		result = ((StylesheetRoot)xpathExprXslParentNode).getXpathDefaultNamespace(); 
    	}
    	else if (xpathExprXslParentNode instanceof ElemLiteralResult) {
    		result = ((ElemLiteralResult)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemLiteralResult)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemVariable) {
    		result = ((ElemVariable)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemVariable)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemFunction) {
    		result = ((ElemFunction)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemFunction)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemTemplate) {
    		result = ((ElemTemplate)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemTemplate)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemApplyTemplates) {
    		result = ((ElemApplyTemplates)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemApplyTemplates)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemCallTemplate) {
    		result = ((ElemCallTemplate)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemCallTemplate)xpathExprXslParentNode).getParentElem()); 
    		}
    	}    	
    	else if (xpathExprXslParentNode instanceof ElemForEach) {
    		result = ((ElemForEach)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemForEach)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemPerformSort) {
    		result = ((ElemPerformSort)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemPerformSort)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemForEachGroup) {
    		result = ((ElemForEachGroup)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemForEachGroup)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemIterate) {
    		result = ((ElemIterate)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemIterate)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemValueOf) {
    		result = ((ElemValueOf)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemValueOf)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemCopyOf) {
    		result = ((ElemCopyOf)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemCopyOf)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemCopy) {
    		result = ((ElemCopy)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemCopy)xpathExprXslParentNode).getParentElem()); 
    		}
    	}    	
    	else if (xpathExprXslParentNode instanceof ElemChoose) {
    		result = ((ElemChoose)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemChoose)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemWhen) {
    		result = ((ElemWhen)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemWhen)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemOtherwise) {
    		result = ((ElemOtherwise)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemOtherwise)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemIf) {
    		result = ((ElemIf)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemIf)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemSequence) {
    		result = ((ElemSequence)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemSequence)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemNumber) {
    		result = ((ElemNumber)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemNumber)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemText) {
    		result = ((ElemText)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemText)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemAttribute) {
    		result = ((ElemAttribute)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemAttribute)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemElement) {
    		result = ((ElemElement)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemElement)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemPI) {
    		result = ((ElemPI)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemPI)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemComment) {
    		result = ((ElemComment)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemComment)xpathExprXslParentNode).getParentElem()); 
    		}
    	}    	
    	else if (xpathExprXslParentNode instanceof ElemNamespace) {
    		result = ((ElemNamespace)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemNamespace)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemAnalyzeString) {
    		result = ((ElemAnalyzeString)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemAnalyzeString)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemMatchingSubstring) {
    		result = ((ElemMatchingSubstring)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemMatchingSubstring)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemNonMatchingSubstring) {
    		result = ((ElemNonMatchingSubstring)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemNonMatchingSubstring)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemTry) {
    		result = ((ElemTry)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemTry)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemCatch) {
    		result = ((ElemCatch)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemCatch)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemMessage) {
    		result = ((ElemMessage)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemMessage)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemAssert) {
    		result = ((ElemAssert)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemAssert)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemNextMatch) {
    		result = ((ElemNextMatch)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemNextMatch)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemMap) {
    		result = ((ElemMap)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemMap)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemMapEntry) {
    		result = ((ElemMapEntry)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemMapEntry)xpathExprXslParentNode).getParentElem()); 
    		}
    	}
    	else if (xpathExprXslParentNode instanceof ElemWithParam) {
    		result = ((ElemWithParam)xpathExprXslParentNode).getXpathDefaultNamespace();
    		
    		if (result == null) {
    			result = getXPathDefaultNamespace(((ElemWithParam)xpathExprXslParentNode).getParentElem()); 
    		}
    	}

    	return result;
    }
    
    /**
     * Method definition, to mutate XPath expression token queue contents by 
     * adding tokens from the supplied array in order, prior to the current 
     * token.
     * 
     * @param newTokenArr						   An array of token string values, to add at 
     *                                             specified position within token queue.
     * @param start1					           Starting token queue index value for token 
     *                                             prefix list.
     * @param start2                               Starting token queue index value for token 
     *                                             suffix list.
     * @param sizeDelta					           Length by which token queue needs to be expanded	
     */
    private void mutateTokenQueue(String[] newTokenArr, int start1, int start2, int sizeDelta) {
    	ObjectVector tokenQueue = m_ops.getTokenQueue();    		      		  
		List<Object> tokenPrefixList = new ArrayList<Object>();
		
		for (int i = start1; i < m_queueMark - 1; i++) {
			Object obj1 = tokenQueue.elementAt(i);
			tokenPrefixList.add(obj1); 
		}

		List<Object> tokenSuffixList = new ArrayList<Object>();
		int tokenQueueSize = tokenQueue.size();
		
		for (int i = start2; i < tokenQueueSize; i++) {
			Object obj1 = tokenQueue.elementAt(i);
			tokenSuffixList.add(obj1);
		}    		  

		tokenQueue.removeAllElements();

		int size1 = tokenPrefixList.size();
		
		for (int j = 0; j < size1; j++) {
			tokenQueue.addElement(tokenPrefixList.get(j));  
		}
		
		for (int i = 0; i < newTokenArr.length; i++) {
		   tokenQueue.addElement(newTokenArr[i]);
		}

		int size2 = tokenSuffixList.size();
		
		for (int j = 0; j < size2; j++) {
			tokenQueue.addElement(tokenSuffixList.get(j)); 
		}

		tokenQueue.setSize(tokenPrefixList.size() + tokenSuffixList.size() + sizeDelta);
    }
    
    /**
     * Mutate XPath expression's token queue, for match pattern to consider
     * XSL stylesheet's xpath-default-namespace value.
     */
    private void mutateTokenQueueXPathMatchPattern() {
    	
    	if (!("/".equals(m_expression) || (Keywords.NODETYPE_ANYELEMENT_STRING).equals(m_expression) || m_expression.contains(":") 
    			                                                   || m_expression.contains("(") 
    			                                                   || m_expression.contains(")") 
    			                                                   || m_expression.contains("@"))) {    		
    		// REVISIT : This implementation supports simple XPath step and union patterns, 
    		// when using XSL attribute xpath-default-namespace.

    		String[] strArr = null;    		
    		if (m_expression.contains("|")) {
    			strArr = m_expression.split("\\|");    			
    			List<String> strList = new ArrayList<String>();    			
    			
    			for (int i = 0; i < strArr.length; i++) {
    				String strValue = (strArr[i]).trim();
    				
    				if (strValue.contains("/")) {
    					String[] strArr1 = strValue.split("/");
    	    			
    					for (int j = 0; j < strArr1.length; j++) {
    	    				String strValue2 = (strArr1[j]).trim();
    	    				strList.add(m_xpathDefaultNamespace + ":" + strValue2);
    	    				
    	    				if (j < (strArr1.length - 1)) {
    	    					strList.add("/");
    	    				}
    	    			}
    				}
    				else {
    					char chr = strValue.charAt(0);
    					String suffixStr1 = strValue.substring(1);
    					String str1 = ((chr == '/') ? ("/" + m_xpathDefaultNamespace + ":" + suffixStr1) : (m_xpathDefaultNamespace + ":" + strValue)); 
    					strList.add(str1);
    				}
    				
    				if (i < (strArr.length - 1)) {
    					strList.add("|");
    				}
    			}

    			strArr = strList.toArray(strArr);
    		}
    		else if (m_expression.contains("/")) {
    		    strArr = m_expression.split("/");
    		    
    		    int newArrSize = strArr.length + (strArr.length - 1);
    			String[] strArr1 = new String[newArrSize];
    			int j = 0;
    			
    			for (int i = 0; i < strArr.length; i++) {
    				String strValue = (strArr[i]).trim();
    				strArr1[j++] = (m_xpathDefaultNamespace + ":" + strValue);
    				
    				if (i < (strArr.length - 1)) {
    					strArr1[j++] = "/"; 
    				}
    			}

    			strArr = strArr1;
    		}
    		else {
    			char chr = m_expression.charAt(0);
    			String suffixStr1 = m_expression.substring(1);
    			String newStr = (chr == '/') ? ("/" + m_xpathDefaultNamespace + ":" + suffixStr1) : 
    				                                                                      (m_xpathDefaultNamespace + ":" + m_expression); 
    			strArr = new String[] { newStr }; 
    		}

    		ObjectVector tokenQueue = m_ops.getTokenQueue(); 
    		tokenQueue.removeAllElements();

    		int j = 0;
    		
    		for (int i = 0; i < strArr.length; i++) {
    			String strValue = strArr[i];
    			
    			if ("|".equals(strValue)) {
    				tokenQueue.addElement("|");
    				j++;
    			}
    			else if ("/".equals(strValue)) {
    				tokenQueue.addElement("/");
    				j++;
    			}
    			else {
    				if (strValue.startsWith("/")) {
    				    tokenQueue.addElement("/");    				    
    				    String strValueSuffix = strValue.substring(1);
    				    int j1 = strValueSuffix.lastIndexOf(':');
    					tokenQueue.addElement(strValueSuffix.substring(0, j1));
    					tokenQueue.addElement(":");
    					tokenQueue.addElement(strValueSuffix.substring(j1 + 1));
    					j += 4;
    				}
    				else {
    					int j1 = strValue.lastIndexOf(':');
    					tokenQueue.addElement(strValue.substring(0, j1));
    					tokenQueue.addElement(":");
    					tokenQueue.addElement(strValue.substring(j1 + 1));
    					j += 3;
    				}    				    				
    			}    			
    		}

    		tokenQueue.setSize(j);

    		m_token = m_xpathDefaultNamespace;
    		m_tokenChar = m_xpathDefaultNamespace.charAt(0);		  
    	}
    }
    
    /**
     * Method definition, to check whether an XPath expression is 
     * with the form prefix/text()[..]/abc, prefix/node()[..]/abc etc.
     * 
     * @return							Boolean value true or false
     */
    private boolean isXPathBuiltInNodeKindExpr() {
  	  
    	boolean result = false;

    	if (tokenIs('/')) {    		
    		if (lookahead('/', 2) && (lookahead(Keywords.NODETYPE_TEXT_STRING, 3) || lookahead(Keywords.NODETYPE_NODE_STRING, 3) 
    				                                       || lookahead(Keywords.NODETYPE_COMMENT_STRING, 3))) {
    			nextToken();
    			
    			result = true;
    		}
    	}
    	else if (lookahead('/', 1) && (lookahead(Keywords.NODETYPE_TEXT_STRING, 2) || lookahead(Keywords.NODETYPE_NODE_STRING, 2) 
    			                                            || lookahead(Keywords.NODETYPE_COMMENT_STRING, 2))) {    		
    		result = true;		  		  
    	}

    	return result;
    }
    
    /**
     * Method definition, to check whether the supplied
     * string value represents XPath built-in function call.
     * 
     * @param str							The supplied string value
     * @return                              Boolean value true or false
     */
    private boolean isXPathBuiltInFunctionCall(String str) {	  
  	  
    	boolean result = false;

    	int strLength = str.length();	  
    	int idx1 = str.indexOf('(');
    	
    	if (idx1 > -1) {
    		char chr2 = str.charAt(strLength - 1);
    		
    		if (chr2 == ')') {
    			String str2 = str.substring(0, idx1); 
    			int funcTok1 = getFunctionToken(str2, XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);
    			int funcTok2 = getFunctionToken(str2, XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI);
    			int funcTok3 = getFunctionToken(str2, XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI);
    			int funcTok4 = getFunctionToken(str2, XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI);
    			
    			if ((funcTok1 > -1) || (funcTok2 > -1) || (funcTok3 > -1) || (funcTok4 > -1)) {
    				result = true;
    			}
    		}
    	}

    	return result;
    }
    
    /**
     * Method definition, to XSL transform the supplied XPath string
     * value of type abc/pqr(), to an equivalent XPath 'for' 
     * expression.
     * 
     * @param xpathExprStr					The supplied XPath string value
     * @param idx1                          An index value within the supplied string,
     *                                      of last occurrence of character '/'.  
     * @return                              An XSL transformation of supplied XPath 
     *                                      string value.
     */
    private String xslTransformXPathExprStr(String xpathExprStr, int idx1) {	  
  	  
    	String result = xpathExprStr;

    	// XPath string lhs value. i.e, for XPath string abc/pqr(), 
    	// this is abc.
    	
    	String str1 = result.substring(0, idx1);
    	
    	// Regex pattern for simple function call syntax. Function
    	// argument should not have the character '('.
    	
    	java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("[a-zA-Z_0-9\\-]+\\s*\\((.[^(])*\\)");
    			
    	String str2 = result.substring(idx1 + 1);
    	boolean isStrRhsFuncCall = (pattern.matcher(str2)).matches();
    	
    	// XPath string lhs value, should be an XPath axes reference, or function call
    	
    	boolean strHasXPathAxisNamePrefix = isStrHasXPathAxisNamePrefix(str1);    	    	    	
		
		java.util.regex.Matcher matcher = pattern.matcher(str1);

    	if ((strHasXPathAxisNamePrefix || matcher.matches()) && isStrRhsFuncCall) {    		    		
    		int idx2 = str2.indexOf('(');
    		String funcName2 = str2.substring(0, idx2);
    		result = "for $v1 in " + str1 + " return " + funcName2 + "($v1)";
    	}

    	return result;
    }
    
    /**
     * XPath parse for inline function expression.
     * 
     * @param seqOrArrayXPathItems			   The supplied empty list to be
     *                                         populated with token strings from
     *                                         current parse position.
     */
    private void xpathParseXPathInlineFunctionExpr(List<String> seqOrArrayXPathItems) {
  	  
    	List<String> inlineFuncBodyXPathStrPartsList = new ArrayList<String>();

    	while (!tokenIs('}') && m_token != null) {
    		if (!lookahead(null, 1)) {
    			inlineFuncBodyXPathStrPartsList.add(m_token);
    		}
    		nextToken();
    	}

    	if (tokenIs('}')) {
    		inlineFuncBodyXPathStrPartsList.add(m_token);
    		nextToken();
    		
    		if (tokenIs(',')) {
    			nextToken();    
    		}
    	}

    	if (inlineFuncBodyXPathStrPartsList.size() > 0) {
    		String xpathExprStr = getXPathStrFromComponentParts(inlineFuncBodyXPathStrPartsList);                 
    		seqOrArrayXPathItems.add(xpathExprStr);
    	}
    }
    
    /**
     * Method definition, to parse an XPath literal map expression.
     * 
     * @param xpathExprTokens						The supplied list to be
     *                                              populated with parse result,
     *                                              from the current parse position.
     */
    private void xpathParseLiteralMapExpr(List<String> xpathExprTokens) {
  	  
    	xpathExprTokens.add(m_token);
    	nextToken();
    	xpathExprTokens.add(m_token);
    	nextToken();

    	while (!tokenIs("}") && (m_token != null)) {
    		if (tokenIs(':')) {
    			xpathExprTokens.add(" " + m_token + " ");
    		}
    		else {
    			xpathExprTokens.add(m_token);
    		}
    		nextToken();
    	}

    	xpathExprTokens.add(m_token);
    	nextToken();
    }
    
    /**
     * Method definition, to parse an XPath parenthesized expression.
     * 
     * This could be, function call's argument list information, or
     * an XPath independent literal sequence expression.
     * 
     * @param xpathExprTokens						The supplied list, to be populated
     *                                              with list of token strings from
     *                                              current parse position.
     */
    private void xpathParseParenthesizedExpr(List<String> xpathExprTokens) {
    	
    	while (!(isStrListHasBalancedParentheses(xpathExprTokens, '(', ')') && 
    			                                                          tokenIs(",")) && (m_token != null)) {
    	   if (!lookahead(null, 1)) {
    		  xpathExprTokens.add(m_token);
    	   }                			
    	   
    	   nextToken();
    	}
    }
    
    /**
     * Method definition, to parse an XPath sequence constructor item
     * expression
     * 
     * @param xpathExprTokens						  The supplied list to be populated,
     *                                                with token strings from current parse
     *                                                position.
     */
    private void xpathParseSequenceConstructorItemExpr(List<String> xpathExprTokens) {
  	  
    	while (!tokenIs(",") && (m_token != null)) {
    		if (!lookahead(null, 1)) {
    			xpathExprTokens.add(m_token);
    		}

    		nextToken();
    	}
    }
    
    /**
     * Method definition, to parse an XPath literal sequence expression, from the
     * current parse position.
     * 
     * @param isSequenceConstructor                     Value to indicate whether, an XPath parse
     *                                                  is for literal sequence constructor.
     * @param isSquareArrayConstructor                  Value to indicate whether, an XPath parse
     *                                                  is for literal square array constructor.
     * @param isCurlyArrayConstructor                   Value to indicate whether, an XPath parse
     *                                                  is for literal curly array constructor.
     * @param seqOrArrayXPathItems                      The supplied list to be populated, with
     *                                                  result from parse from the current parse position.
     * @throws TransformerException
     */
    private void xpathParseLiteralSequenceExpr(boolean isSequenceConstructor, boolean isSquareArrayConstructor,
  		                                                                      boolean isCurlyArrayConstructor, 
  		                                                                      List<String> seqOrArrayXPathItems) throws TransformerException {
  	  if (tokenIs(Keywords.FUNCTION)) {
  		  // An XPath expression parse of 'inline function expression'
  		  xpathParseXPathInlineFunctionExpr(seqOrArrayXPathItems);
  	  }
  	  else if (tokenIs('[')) {
  		  StringBuffer arrStrBuff = new StringBuffer();
  		  
  		  arrStrBuff.append(m_token);
  		  nextToken();

  		  while (!((tokenIs(',') && StringUtil.isStrHasBalancedParentheses(arrStrBuff.toString(), '[',']')) || 
  																								  (isSequenceConstructor && tokenIs(')')) || 
  																								  (isSquareArrayConstructor && tokenIs(']')) || 
  																								  (m_token == null))) {           		 
  			  arrStrBuff.append(m_token);
  			  nextToken();
  		  }

  		  if (tokenIs(']') && !lookahead(null, 1)) {
  			  arrStrBuff.append(m_token);
  			  consumeExpected(']');
  		  }

  		  String str1 = arrStrBuff.toString();
  		  seqOrArrayXPathItems.add(str1);

  		  if (tokenIs(',') || (isSequenceConstructor && tokenIs(')')) || (isSquareArrayConstructor && tokenIs(']'))) {            		
  			  nextToken();            	    
  		  }
  	  }              
  	  else {
  		  List<String> xpathExprTokens = new ArrayList<String>();                 

  		  if (tokenIs(Keywords.MAP)) {
  			  xpathParseLiteralMapExpr(xpathExprTokens);
  		  }
  		  else {
  			  if ((lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))) || isDfcBegin(m_token)) {
  				  // An XPath literal sequence constructor item, is an XPath
  				  // built-in  function call, or an XPath dynamic function call.
  				  xpathParseParenthesizedExpr(xpathExprTokens);
  			  }
  			  else if (tokenIs('(')) {
  				  // An XPath literal sequence constructor item, is itself 
  				  // an XPath literal sequence constructor item.
  				  xpathExprTokens.add(m_token);
  				  consumeExpected('(');
  				  xpathParseParenthesizedExpr(xpathExprTokens);                		
  			  }
  			  else {
  				  xpathParseSequenceConstructorItemExpr(xpathExprTokens);
  			  }
  		  }

  		  if (xpathExprTokens.size() > 0) {
  			  String seqOrArrayItemXPath = getXPathStrFromComponentParts(xpathExprTokens);
  			  
  			  if (isSequenceConstructor && seqOrArrayItemXPath.endsWith(")")) {
  				  seqOrArrayItemXPath = seqOrArrayItemXPath.substring(0, seqOrArrayItemXPath.length());    
  			  }
  			  else {
  				  boolean xpathExprCompletesLiteralArray = (isSquareArrayConstructor && seqOrArrayItemXPath.endsWith("]")) || 
  						                                                               (isCurlyArrayConstructor && seqOrArrayItemXPath.endsWith("}"));
  				  
  				  if (xpathExprCompletesLiteralArray) {
  					  seqOrArrayItemXPath = seqOrArrayItemXPath.substring(0, seqOrArrayItemXPath.length());    
  				  }
  			  }

  			  seqOrArrayXPathItems.add(seqOrArrayItemXPath);
  		  }

  		  if (m_token != null) {
  			  nextToken();   
  		  }
  	   }
    }
    
    /**
     * Method definition, to normalize XPath expression string,
     * containing one or more, map expression literals (i.e, map {...}).
     * 
     * This method, replaces map expression substrings like a:b to a : b.
     * 
     * @param expression				The supplied XPath expression string
     * @return                          The modified XPath expression string
     */
    private String normalizeMapKeyValueSeparator(String expression) {
  	  
    	String result = null;

    	String str1 = expression;    	
    	
    	List<RegexMatchInfo> regexMatchInfoList = XPath3RegexUtil.getRegexMatchInfoList("map\\s*\\{.*\\}", str1);

    	int size1 = regexMatchInfoList.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    		RegexMatchInfo regexMatchInfo = regexMatchInfoList.get(idx);
    		int m = regexMatchInfo.getStartIdx();
    		int n = regexMatchInfo.getEndIdx();
    		String prefixStr = str1.substring(0, m);
    		String suffixStr = str1.substring(n);
    		String mapExprStr = str1.substring(m, n);
    		mapExprStr = mapExprStr.replace(":", " : ");
    		
    		str1 = (prefixStr + mapExprStr + suffixStr);
    	}

    	result = str1;

    	return result;
    }
    
    /**
     * XPath 3.1 parse of dynamic function call syntax.
     * 
     * @param opPos                     An integer value, that contributes 
     *                                  to index within XPath compile op map.
     * @throws TransformerException
     */
    private void xpathParseDynamicFuncCall(int opPos) throws TransformerException {
    	
    	appendOp(2, OpCodes.XPath3OpCodes.OP_DYNAMIC_FUNCTION_CALL);
    	    	
    	String funcRefVarName = null;    	
    	
    	if ((m_tokenChar == '(') && (lookahead('$', 1)) && (lookahead(')', 3))) {
    	   consumeExpected('(');    	   
    	   nextToken();  // consume '$'
    	   funcRefVarName = m_token;
    	   nextToken();
    	   consumeExpected(')');
    	   consumeExpected('(');
    	}
    	else {
    	   nextToken();  // consume '$'
    	   funcRefVarName = m_token;
    	   nextToken();
       	   consumeExpected('(');
    	}

    	// XPath parse for dynamic function call argument information          

    	XPathDynamicFunctionCall xpathDynamicFunctionCall = new XPathDynamicFunctionCall();       
    	xpathDynamicFunctionCall.setFuncRefVarName(funcRefVarName);

    	if (!tokenIs(')')) {
    		// Function call argument list is not empty

    		TokenQueuePosition prevTokenQueuePos = new TokenQueuePosition(m_queueMark, m_tokenChar, m_token);

    		StringBuffer strBuff = new StringBuffer();
    		
    		while (m_token != null) {
    			strBuff.append(m_token);    		   
    			nextToken();
    		}

    		/**
    		 * XPath parse for chained access of consecutive specification
    		 * (with chaining of two or more XPath expressions) of XPath
    		 * dynamic function call, map and array information lookup
    		 * syntax.
    		 */

    		boolean isDynamicFuncCallChainedAccess = false;

    		String strValue = strBuff.toString();
    		String[] xpathExprStrArr = strValue.split("\\)\\(");    	   
    		
    		if (xpathExprStrArr.length > 1) {
    			String arrLastItemStr = xpathExprStrArr[xpathExprStrArr.length - 1];
    			int arrLastItemStrLength = arrLastItemStr.length();
    			
    			// Removing ')' if present, from string value of array's last item
    			
    			if ((arrLastItemStrLength > 1) && (arrLastItemStr.charAt(arrLastItemStrLength - 1) == ')')) {    			  
    				String lastArgStr = arrLastItemStr.substring(0, arrLastItemStrLength - 1);
    				xpathExprStrArr[xpathExprStrArr.length - 1] = lastArgStr; 
    			}

    			for (int idx = 0; idx < xpathExprStrArr.length; idx++) {
    				String str1 = xpathExprStrArr[idx];
    				
    				if (str1.contains("(") || str1.contains(")")) {
    					break; 
    				}
    				else if (idx == (xpathExprStrArr.length - 1)) {
    					isDynamicFuncCallChainedAccess = true; 
    				}
    			}
    		}    	   

    		if (isDynamicFuncCallChainedAccess) {
    			xpathDynamicFunctionCall.setFuncRefVarName(funcRefVarName);
    			xpathDynamicFunctionCall.setChainedArgXPathStrArray(xpathExprStrArr); 
    		}
    		else {
    			List<String> argList = new ArrayList<>();

    			restoreTokenQueueXPathParsePos(prevTokenQueuePos);

    			List<String> argDetailsStrPartsList = new ArrayList<String>();

    			// We specify here a temporary function call argument delimiter 
    			// string, for this processing.       
    			String delim = "t0_" + (UUID.randomUUID()).toString();

    			while (m_token != null && isXPathDynamicFuncCallParseAhead(argDetailsStrPartsList, delim)) {
    				// no op
    			}

    			m_dynamicFunctionCallArgumentMarker = false;

    			int startIdx = 0;
    			int idxDelim;       
    			
    			while (argDetailsStrPartsList.contains(delim) && (idxDelim = argDetailsStrPartsList.indexOf(delim)) != -1) {
    				List<String> lst1 = argDetailsStrPartsList.subList(startIdx, idxDelim);

    				String xpathStr = getXPathStrFromComponentParts(lst1);

    				argList.add(xpathStr);

    				List<String> lst2 = argDetailsStrPartsList.subList(idxDelim + 1, argDetailsStrPartsList.size());

    				argDetailsStrPartsList = lst2; 
    			}

    			if (argDetailsStrPartsList.size() > 0) {
    				String xpathStr = getXPathStrFromComponentParts(argDetailsStrPartsList);
    				argList.add(xpathStr);
    			}

    			xpathDynamicFunctionCall.setArgList(argList);

    			if (argList.size() > 0) {
    				mutateXPathDynamicFuncCallReference(xpathDynamicFunctionCall, argList);
    			}

    			consumeExpected(')');
    		}    	       	   
    	}

    	m_xpathDynamicFunctionCallList.add(xpathDynamicFunctionCall);

    	m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    			                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    }
    
    /**
     * Method definition, to do XPath parse of literal empty sequence 
     * expression followed by XPath general comparison operator and 
     * an XPath rhs operand.
     *   
     * @throws TransformerException
     */
    private void xpathParseEmptySequenceGeneralCmp() throws TransformerException {
    	
    	List<String> seqOrArrayXPathItems = new ArrayList<String>();

    	int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    	consumeExpected(')');                            

    	seqOrArrayXPathItems.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

    	m_xpathSequenceConstructor = new XPathSequenceConstructor();              
    	m_xpathSequenceConstructor.setSequenceConstructorXPathParts(seqOrArrayXPathItems);

    	boolean isXPathGeneralCmp = false;
    	
    	if (tokenIs("=")) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();
    		
    		insertOp(opPos, 2, OpCodes.OP_EQUALS);
    	}
    	else if (tokenIs('>') && lookahead('=', 1)) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();
    		nextToken();

    		insertOp(opPos, 2, OpCodes.OP_GTE); 
    	}
    	else if (tokenIs('>')) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();

    		insertOp(opPos, 2, OpCodes.OP_GT); 
    	}
    	else if (tokenIs('<') && lookahead('=', 1)) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();
    		nextToken();

    		insertOp(opPos, 2, OpCodes.OP_LTE); 
    	}
    	else if (tokenIs('<')) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();

    		insertOp(opPos, 2, OpCodes.OP_LT); 
    	}
    	else if (tokenIs('!') && lookahead('=', 1)) {
    		isXPathGeneralCmp = true;

    		appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    		nextToken();
    		nextToken();

    		insertOp(opPos, 2, OpCodes.OP_NOTEQUALS); 
    	}

    	if (isXPathGeneralCmp) {
    		if (tokenIs('(')) {
    			consumeExpected('(');    		

    			List<String> seqConstructorXPathParts = new ArrayList<String>();
    			xpathParseSequenceOrArrayLiteralConstructor(seqConstructorXPathParts, '(', ')');
    			consumeExpected(')');

    			appendOp(2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    			m_xpathSequenceConstructor2 = new XPathSequenceConstructor();              
    			m_xpathSequenceConstructor2.setSequenceConstructorXPathParts(seqConstructorXPathParts);
    		}
    		else {
    			Expr(); 
    		}

    		m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    				                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    	}
    	else if (tokenIs(Keywords.XPATH_ARROW_OP) && lookahead("apply", 1) && lookahead('(', 2)) {
    		error(XPATHErrorResources.ER_FN_APPLY_WRONG_ARG, new Object[]{});
    	}
    	else {
    		// Resume XPath parse, using the same token queue
    		m_queueMark = 0;            		  
    		nextToken();            		  
    		ExprSingle();
    	}
    }
    
    /**
     * Method definition, to restore XPath parse position to, 
     * a particular previous saved state.
     * 
     * @param tokQueuePos                   The supplied XPath parse position represented 
     *                                      by TokenQueuePosition object instance, within 
     *                                      an XPath parse token queue, where the current 
     *                                      XPath parse position has to be set. 
     *                                    
     *                                      After this method has been called, the function 
     *                                      call nextToken(), shall read the token from the 
     *                                      position specified by the supplied TokenQueuePosition 
     *                                      object instance.
     *                                        
     */
    private void restoreTokenQueueXPathParsePos(TokenQueuePosition tokQueuePos) {
    	m_queueMark = tokQueuePos.getQueueMark();
    	m_tokenChar = tokQueuePos.getTokenChar();
    	m_token = tokQueuePos.getToken();	
    }
    
    /**
     * Method definition, to do XPath parse of literal sequence
     * constructor followed by XPath general comparison operator
     * and an XPath rhs operand.
     * 
     * An XPath literal sequence constructor lhs operand, should have
     * at-least two XPath literal item constructor expressions.
     * 
     * @throws TransformerException
     */
    private void xpathParseSequenceGeneralCmp() throws TransformerException {
    	
    	StringBuffer strBuff = new StringBuffer();
    	
    	strBuff.append(m_token + " ");
    	consumeExpected('(');
    	
    	while (m_token != null) {
    		strBuff.append(m_token + " ");        			 
    		
    		if (StringUtil.isStrHasBalancedParentheses(strBuff.toString(), '(', ')')) {
    			consumeExpected(')');

    			break; 
    		}

    		nextToken();
    	}

    	String lStr = (strBuff.toString()).trim();        		  
    	
    	if (!lStr.contains(",")) {
    		// Resume XPath parse, using the same token queue
    		m_queueMark = 0;
    		nextToken();       		  
    		ExprSingle();

    		return; 
    	}

    	String rStr = null;
    	String xpathOp = null;

    	strBuff = new StringBuffer();

    	if (tokenIs('=')) {        			 
    		xpathOp = m_token;
    		nextToken();
    	}
    	else if (tokenIs('>') && lookahead('=', 1)) {         			 
    		xpathOp = ">=";
    		nextToken();
    		nextToken();
    	} 
    	else if (tokenIs('>')) {        			 
    		xpathOp = m_token;
    		nextToken();
    	}
    	else if (tokenIs('<') && lookahead('=', 1)) {         			 
    		xpathOp = "<=";
    		nextToken();
    		nextToken(); 
    	}
    	else if (tokenIs('<')) {        			 
    		xpathOp = m_token;
    		nextToken();
    	}
    	else if (tokenIs('!') && lookahead('=', 1)) {
    		xpathOp = "!=";
    		nextToken();
    		nextToken(); 
    	}        		          		  

    	if (xpathOp != null) {        		  
    		while (m_token != null) {
    			strBuff.append(m_token + " ");
    			nextToken();
    		}

    		rStr = (strBuff.toString()).trim();

    		if (rStr.length() > 0) {
    			int opPos = m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH);

    			m_sequenceBinaryOpExpr = new XPathSequenceBinaryOpExpr();

    			lStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(lStr);
    			
    			rStr = StringUtil.xmlNsSeparatorWhitespaceNormalization(rStr);

    			m_sequenceBinaryOpExpr.setLeftStr(lStr);
    			m_sequenceBinaryOpExpr.setRightStr(rStr);
    			m_sequenceBinaryOpExpr.setXPathOpStr(xpathOp);

    			insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQ_BINARY_EXPR);

    			m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH,
    					                                    m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);
    		}
    		else {
    			// Resume XPath parse, using the same token queue
    			
    			m_queueMark = 0;    			
    			nextToken();       		      			
    			ExprSingle();
    		}
    	}
    	else {
    		// Resume XPath parse, using the same token queue
    		m_queueMark = 0;
    		nextToken();       		  
    		ExprSingle();
    	}
     }
    
    /**
     * Method definition, to do XPath expression substring 
     * replacement like *:abc, to *[local-name()='abc'] that 
     * is known to work with Xalan-J. 
     * 
     * @param xpathExprStr              The supplied XPath expression
     *                                  string.
     * @return                          String value after replacement.
     */
     private String replaceXPathExprStrNs(String xpathExprStr) {

    	 String result = null;

    	 String expr1 = xpathExprStr; 

    	 java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\*\\:\\w+");
    	 java.util.regex.Matcher matcher = pattern.matcher(expr1);    
    	 
    	 while (matcher.find()) {
    		 int startIdx = matcher.start();
    		 int endIdx = matcher.end();
    		 
    		 String localName = expr1.substring(startIdx + 2, endIdx);
    		 String replacementStr = "*[local-name()='" + localName + "']";
    		 String prefix = expr1.substring(0, startIdx); 
    		 String suffix = expr1.substring(endIdx);
    		 
    		 expr1 = (prefix + replacementStr + suffix);
    	 }

    	 matcher.reset();

    	 result = expr1; 

    	 return result;
     }
     
     /**
      * Method definition, to normalize the supplied XPath expression
      * string, before calling method Lexer.tokenize(...), for XPath 
      * expressions of type 'select'.
      * 
      * @param expression                    The supplied XPath expression string
      * @return                              The normalized XPath expression string
      * @throws TransformerException
      */
     private String normalizeXPathExprStr(String expression) throws TransformerException {
    	 
    	 String result = null;

    	 String xpathExprStr = expression;
    	 
    	 xpathExprStr = xpathExprStr.replaceAll("child::element()", "child::*");
    	 
    	 Pattern pattern1 = Pattern.compile("(\\*|\\w+)\\:\\(\\:\\w+\\:\\)(\\*|\\w+)");
    	 Matcher matcher1 = pattern1.matcher(xpathExprStr);

    	 if (matcher1.matches()) {
    		 throw new TransformerException("XPST0003 : An XPath 3.1 comment syntax error, within XPath expression "
																				    				 + "string '" + xpathExprStr + "'. "
																				    				 + "An XPath comment, cannot appear between the ncname and the colon."); 
    	 }

    	 pattern1 = Pattern.compile("(\\*|\\w+)\\(\\:\\w+\\:\\)\\:(\\*|\\w+)");
    	 matcher1 = pattern1.matcher(xpathExprStr);

    	 if (matcher1.matches()) {
    		 throw new TransformerException("XPST0003 : An XPath 3.1 comment syntax error, within XPath expression "
																				    				 + "string '" + xpathExprStr + "'. "
																				    				 + "Within an XML name string, an XPath comment, cannot appear between namespace prefix and colon."); 
    	 }

    	 pattern1 = Pattern.compile("(\\*|\\w+)\\s+\\:(\\*|\\w+)");
    	 matcher1 = pattern1.matcher(xpathExprStr);

    	 if (matcher1.matches()) {
    		 throw new TransformerException("XPST0003 : An XPath 3.1 XML name syntax error, within XPath expression "
																				    				  + "string '" + xpathExprStr + "'. "
																				    				  + "Within an XML name string, whitespace cannot appear between the namespace prefix and the colon."); 
    	 }
    	 
    	 pattern1 = Pattern.compile("(\\*|\\w+)\\:\\s+(\\*|\\w+)");
    	 matcher1 = pattern1.matcher(xpathExprStr);

    	 if (matcher1.matches()) {
    		 throw new TransformerException("XPST0003 : An XPath 3.1 XML name syntax error, within XPath expression "
																				    				  + "string '" + xpathExprStr + "'. "
																				    				  + "Within an XML name string, whitespace cannot appear between the colon and ncname."); 
    	 }

    	 pattern1 = Pattern.compile("(\\*|\\w+)\\:");
    	 matcher1 = pattern1.matcher(xpathExprStr);

    	 if (matcher1.matches()) {
    		 throw new TransformerException("XPST0003 : An XPath expression string has syntax error. An XPath expression contains an unexpected character ':'."); 
    	 }
    	 
    	 if (xpathExprStr.endsWith("//")) {
    		 throw new TransformerException("XPST0003 : An XPath expression has an unexpected trailing token '//'.");
    	 }
    	 
    	 if (!"/".equals(xpathExprStr) && xpathExprStr.endsWith("/")) {
    		int size1 = xpathExprStr.length();
    		
    		if (!(xpathExprStr.charAt(size1 - 2) == ' ')) {
    		   throw new TransformerException("XPST0003 : An XPath expression has an unexpected trailing token '//'.");	
    		}
    	 }
    	 
    	 pattern1 = Pattern.compile("([0-9]*\\.)?[0-9]+\\[\\.\\.\\]");
    	 matcher1 = pattern1.matcher(xpathExprStr);
    	 
    	 if (matcher1.matches()) {
    		throw new TransformerException("XPTY0020 : An XPath axis step .. cannot be used within a predicate, since context item is not an xdm node.");
    	 }
    	 
    	 pattern1 = Pattern.compile("([0-9]*\\.)?[0-9]+\\[element\\(\\)\\]");
    	 matcher1 = pattern1.matcher(xpathExprStr);
    	 
    	 if (matcher1.matches()) {
     		throw new TransformerException("XPTY0020 : An XPath axis step child::element() cannot be used within a predicate, since "
     																											             + "context item is not an xdm node.");
     	 }
    	 
    	 pattern1 = Pattern.compile("([0-9]*\\.)?[0-9]+/.*");
    	 matcher1 = pattern1.matcher(xpathExprStr);
    	 
    	 if (matcher1.matches()) {
    		throw new TransformerException("XPTY0019 : An XPath expression '/' first operand should be a node. The supplied value is an xdm atomic type.");
    	 }
    	 
    	 xpathExprStr = xpathExprStr.trim();
    	 
    	 if ((xpathExprStr.startsWith("'") && xpathExprStr.endsWith("'")) || 
    		 (xpathExprStr.startsWith("\"") && xpathExprStr.endsWith("\""))) {
    		 // The supplied XPath expression string is a literal
    		 
    		 // If there are any XPath comments within the, supplied 
    		 // XPath expression string, removing them before processing.
    		 
    		 if (StringUtil.isStrHasXPathBalancedCommentDelim(xpathExprStr)) {    	
        		 xpathExprStr = StringUtil.removeXPathComments(xpathExprStr);
        		 
        		 return xpathExprStr;
        	 }
        	 else {
        		 error(XPATHErrorResources.ER_UNCLOSED_XPATH_COMMENT, new Object[]{});
        	 }
    	 }    	   

    	 int idx_a = xpathExprStr.indexOf(Keywords.XPATH_ARROW_OP);
    	 
    	 if ((idx_a != -1) && (xpathExprStr.length() > 2) && !Character.isWhitespace(xpathExprStr.charAt(idx_a - 1))) {
    		 // Whitespace fix, for XPath xpathExprStr string that
    		 // has one or more substrings '=>' (an XPath, arrow operator)
    		 
    		 xpathExprStr = xpathExprStr.replace(Keywords.XPATH_ARROW_OP, " =>");
    	 }

    	 int idx2 = xpathExprStr.lastIndexOf('/');

    	 if ((idx2 != -1) && xpathExprStr.contains("(") && xpathExprStr.contains(")")) {
    		 // XPath xpathExprStr strings of type abc/pqr(), are transformed
    		 // to equivalent XPath 'for' xpathExprStrs.
    		 
    		 xpathExprStr = xslTransformXPathExprStr(xpathExprStr, idx2);
    	 }

    	 // XPath xpathExprStr strings of type $varName/position(), are transformed
    	 // to equivalent XPath 'for' xpathExprStrs.
    	 
    	 idx2 = xpathExprStr.indexOf('/');

    	 if (idx2 != -1) {
    		 String str1 = xpathExprStr.substring(0, idx2);
    		 
    		 if ((str1.length() > 1) && (xpathExprStr.length() > (idx2 + 1))) {
    			 String str2 = xpathExprStr.substring(idx2 + 1);
    			 
    			 if ((str1.startsWith("$") && !str1.contains(" ")) && ("position()".equals(str2.trim()))) {
    				 String varName = str1.substring(1); 
    				 xpathExprStr = "for $i in 1 to count($" + varName + ") return $i";
    			 }
    		 }
    	 }
    	 
    	 if (xpathExprStr.equals(expression)) {
    		 // Transforming XPath string with form (..)/func(), 
    		 // to let $x := xpath_str return $x/func().
    		 
    		 idx2 = xpathExprStr.lastIndexOf('/');

    		 if ((idx2 != -1) && (xpathExprStr.length() > (idx2 + 1))) {
    			 String xpathStr1 = xpathExprStr.substring(0, idx2);    		   
    			 String xpathStr2 = xpathExprStr.substring(idx2 + 1);

    			 if (xpathStr1.startsWith("(") && xpathStr1.endsWith(")")) {
    				 // Function call without arguments, regex pattern
    				 
    				 java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\w+\\(\\)");
    				 java.util.regex.Matcher matcher = pattern.matcher(xpathStr2);

    				 if (matcher.matches()) {
    					 String funcName = xpathStr2.substring(0, xpathStr2.indexOf('('));  

    					 xpathExprStr = "let $x := " + xpathStr1 + " return $x/" + funcName + "()";
    				 }
    			 }
    		 }
    	 }

    	 // If there are any XPath comments within the, supplied 
		 // XPath expression string, removing them before processing.
    	 
    	 if (StringUtil.isStrHasXPathBalancedCommentDelim(xpathExprStr)) {    	
    		 xpathExprStr = StringUtil.removeXPathComments(xpathExprStr);
    	 }
    	 else {
    		 error(XPATHErrorResources.ER_UNCLOSED_XPATH_COMMENT, new Object[]{});
    	 }
    	 
    	 String str1 = xpathExprStr.replaceAll("\\s+", "");
    	 
    	 if (str1.startsWith("//(") && str1.endsWith(")")) {
    		/**
    		 * An XPath expression, //(...) is equivalent to //...
    		 */
    		 
    		int x1 = xpathExprStr.indexOf('(');
    		int x2 = xpathExprStr.lastIndexOf(')');
    		
    		String str2 = xpathExprStr.substring(x1 + 1, x2);
    		
    		xpathExprStr = "//" + str2;
    	 }
    	 else if (str1.startsWith("/(") && str1.endsWith(")")) {
    		 /**
     		 * An XPath expression, /(...) is equivalent to /...
     		 */
     		 
     		int x1 = xpathExprStr.indexOf('(');
     		int x2 = xpathExprStr.lastIndexOf(')');
     		
     		String str2 = xpathExprStr.substring(x1 + 1, x2);
     		
     		xpathExprStr = "/" + str2; 
    	 }    	

    	 xpathExprStr = normalizeMapKeyValueSeparator(xpathExprStr);

    	 xpathExprStr = replaceXPathExprStrNs(xpathExprStr);

    	 result = xpathExprStr;    	 

    	 return result;
     }
     
     /**
      * Method definition, to get a string from the supplied 
      * string, where the resulting string consists of the 
      * supplied string's substring from index 0 upto index str.length() - 2.  
      * 
      * @param str                 The supplied string value
      * @return                    The desired substring
      */
     private String trimTrailingChar(String str) {    	 
    	 String result = null;
    	 
    	 result = str.substring(0, str.length() - 1);
    	 
    	 return result;
     }
     
     /**
      * Method definition, to do XPath parse for function call 
      * fn:random-number-generator parameter use like: 
      * 
      * fn:random-number-generator()?permute
      * fn:random-number-generator()?permute(..), 
      * fn:random-number-generator()?next()?permute(..)
      * 
      * @param funcSuffix                     Supplied, partially computed fn:random-number-generator 
      *                                       suffix, string.
      * @return                               fn:random-number-generator suffix, string value.
      * @throws TransformerException
      */
     private String xpathParseRandomNumGeneratorPermute(String funcSuffix) throws TransformerException {    	 
    	 
    	 String result = null;

    	 consumeExpected(Keywords.PERMUTE);

    	 if (tokenIs('(')) {
    		 consumeExpected('(');
    		 
    		 StringBuffer strBuff = new StringBuffer();
    		 String str1 = null;

    		 strBuff.append(funcSuffix);
    		 strBuff.append("(");
    		 
    		 boolean isXPathExprOk = false;

    		 while (m_token != null) {
    			 strBuff.append(m_token + " ");
    			 str1 = (strBuff.toString()).trim();

    			 if (tokenIs(')') && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    				 consumeExpected(')');

    				 isXPathExprOk = true;

    				 break; 
    			 }

    			 nextToken();
    		 }

    		 if (isXPathExprOk) {
    			 if (!"permute()".equals(str1)) {
    			    result = str1;
    			 }
    			 else {
    				error(XPATHErrorResources.ER_FN_RANDOM_NUMBER_GENERATOR2, new Object[]{}); 
    			 }
    		 }
    		 else {
    			 error(XPATHErrorResources.ER_FN_RANDOM_NUMBER_GENERATOR, new Object[]{});
    		 }
    	 }
    	 else {
    		 result = funcSuffix; 
    	 }

    	 return result;
      }
     
      /**
       * Method definition, to check whether an XPath expression
       * string represents an empty sequence.
       * 
       * @param xpathExprStr                      The supplied XPath expression
       *                                          string.
       * @return                                  Boolean value true or false
       */
      private boolean isXPathExprStrEmptySeq(String xpathExprStr) {

    	 boolean result = true;

    	 int size1 = xpathExprStr.length();

    	 for (int idx = 0; idx < size1; idx++) {
    		 char chr = xpathExprStr.charAt(idx);

    		 if (!((chr == '(') || (chr == ')') || (chr == ',') || (chr == ' '))) {
    			 result = false;

    			 break;
    		 }
    	 }
    	 
    	 return result;
      }
      
      /**
       * Method definition, to check whether the supplied
       * string value is a numeric literal.
       * 
       * @param str                     The supplied string value
       * @return                        Boolean value true, or false
       */
      private boolean isNumericLiteral(String str) {
         
    	 boolean result = false;
    	 
    	 try {
    		new BigDecimal(str);
    		
    		result = true;
    	 }
    	 catch (NumberFormatException ex) {
    		// No op 
    	 }
    	 
    	 return result;
      }
  
      /**
       * Method definition, to do XPath parse for a function
       * argument which is an XPath literal empty sequence.
       * 
       * @param opPos
       * @throws TransformerException
       */
      private void xpathParseArgumentEmptySequence(int opPos) throws TransformerException {
    	  
    	  consumeExpected('(');
    	  
    	  consumeExpected(')');                            

    	  insertOp(opPos, 2, OpCodes.XPath3OpCodes.OP_SEQUENCE_CONSTRUCTOR_EXPR);

    	  List<String> seqConstructorXPathParts = new ArrayList<String>();
    	  seqConstructorXPathParts.add(XPATH_EXPR_STR_EMPTY_SEQUENCE);

    	  List<XPathSequenceConstructor> seqConsList = m_xpathSequenceConsFuncArgs.getSeqFuncArgList();
    	  XPathSequenceConstructor xPathSeqConstructor = new XPathSequenceConstructor();                 
    	  xPathSeqConstructor.setSequenceConstructorXPathParts(seqConstructorXPathParts);    	

    	  seqConsList.add(xPathSeqConstructor);

    	  List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    	  funcArgUsedSeq.add(Boolean.valueOf(false));
    	  
    	  if ((tokenIs(Keywords.PLUS) || tokenIs(Keywords.MINUS) || tokenIs(Keywords.MULT) || tokenIs(Keywords.DIV) || tokenIs(Keywords.MOD) 
    			                                            || tokenIs(Keywords.IDIV) || tokenIs(Keywords.TO) || tokenIs(Keywords.VC_EQ) 
    			                                            || tokenIs(Keywords.VC_NE) || tokenIs(Keywords.VC_GT) || tokenIs(Keywords.VC_LT)
    			                                            || tokenIs(Keywords.VC_LE) || tokenIs(Keywords.VC_GE)) && !lookahead(null, 1)) {	      	
    		  String str1 = m_token;
    		  
    		  nextToken();
    		  
    		  StringBuffer strBuff = new StringBuffer();
    		  String str2 = null;
    		  
    		  boolean isXPathExprOk = false;
    		  
    		  /**
			   * Check for the well-formedness of XPath 3.1 operator's 
			   * second operand, and omit the second argument.
			   */
    		  
    		  if (tokenIs('(')) {
    			  // An XPath 3.1 operator's second operand is a literal
   			      // sequence constructor.
    			  
    			  while (m_token != null) {
    				 strBuff.append(m_token + " ");
    				 str2 = (strBuff.toString()).trim();
    				 
    				 if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) && 
    						                                                         StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    					consumeExpected(')'); 
    					 
    					isXPathExprOk = true;
    					
    					break;
    				 }
    				 
    				 nextToken();
    			  }
    			  
    			  if (!isXPathExprOk) {
    				 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ str1 + " ..." }); 
    			  }
    		  }
    		  else if (lookahead('(', 1) || (lookahead(':', 1) && lookahead('(', 3))) {
    			  // An XPath 3.1 operator's second operand is a function call
    			  
    			  if (lookahead('(', 1)) {
    				  nextToken();    				     				 
    			  }
    			  else if (lookahead(':', 1) && lookahead('(', 3)) {
    				  nextToken();    				      				  
    				  consumeExpected(':');
    				  nextToken();
    			  }
    			  
    			  while (m_token != null) {
    				  strBuff.append(m_token + " ");
    				  str2 = (strBuff.toString()).trim();

    				  if (tokenIs(')') && (lookahead(')', 1) || lookahead(',', 1)) && 
    						                                                          StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    					  consumeExpected(')'); 

    					  isXPathExprOk = true;

    					  break;
    				  }

    				  nextToken();
    			  }    				      				  
    			  
    			  if (!isXPathExprOk) {
					  error(XPATHErrorResources.ER_UNEXPECTED_TOKEN_1, new Object[]{ str1 + " ..." }); 
				  }
    		  }
    		  else {
    			  if (tokenIs(')') && lookahead(null, 1)) {
        			 error(XPATHErrorResources.ER_UNEXPECTED_TOKEN, new Object[]{ m_token, str1 });
        		  }

        		  nextToken(); 
    		  }    		  
    	  }	      		      	
    	  else if (tokenIs(Keywords.IS) || (tokenIs(">") && lookahead(Keywords.EQUAL, 1))
    			                        || (tokenIs("<") && lookahead(Keywords.EQUAL, 1))
    			                        || (tokenIs("!") && lookahead(Keywords.EQUAL, 1)) 
    			                        ||  tokenIs(Keywords.EQUAL)) {

    		  if (tokenIs(">")) {
    			  consumeExpected('>');
    			  
    			  consumeExpected('=');
    		  }
    		  else if (tokenIs("<")) {
    			  consumeExpected('<');
    			  
    			  consumeExpected('=');
    		  }
    		  else if (tokenIs("!")) {
    			  consumeExpected('!');
    			  
    			  consumeExpected('=');
    		  }
    		  else {
    			  nextToken();
    		  }

    		  if (tokenIs(',') || tokenIs(')')) {
    			  error(XPATHErrorResources.ER_IS_EXPR_1, new Object[]{ m_token });
    		  }
    		  else {
    			  /**
    			   * An XPath operator 'is', '>=', '<=', '!=', '=' first operand is
    			   * an empty sequence, therefore the result of an XPath operator 
    			   * evaluation is an empty sequence. We skip further tokens for this 
    			   * function argument.
    			   */

    			  StringBuffer strBuff = new StringBuffer();

    			  String str1 = null;

    			  while (m_token != null) {
    				  strBuff.append(m_token + " ");
    				  str1 = (strBuff.toString()).trim();

    				  if (tokenIs(',')) {
    					  String str2 = (str1.substring(0, str1.length() - 1)).trim();

    					  if (StringUtil.isStrHasBalancedParentheses(str2, '(', ')')) {
    						  break;  
    					  }
    				  }
    				  else if (tokenIs(')') && lookahead(')', 1) && StringUtil.isStrHasBalancedParentheses(str1, '(', ')')) {
    					  consumeExpected(')');

    					  break;
    				  }
    				  else if (tokenIs(')') && lookahead(null, 1)) {	      				    	      				   
    					  break;
    				  }

    				  nextToken();
    			  }
    		  }
    	  }        	  
      }
      
      /**
       * Method definition, to do XPath parse for the,
       * XPath 3.1 arrow operator expression after an
       * XPath operator like >, >= etc.
       */
      private void xpathParseArrowOpAfterRelnOp() {
    	  
    	  StringBuffer strBuff = new StringBuffer();
    	  String str1 = null;

    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");

    		  nextToken();
    	  }

    	  str1 = (strBuff.toString()).trim();

    	  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    	  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1); 

    	  XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    	  xpathIdentityExpr.setXpathExprStr(str1);
    	  
    	  m_xpathIdentityExprList.add(xpathIdentityExpr);
      }
      
      /**
       * Method definition, to XSL transform the 
       * token object to a string value.
       * 
       * @param obj1                 The supplied token object, 
       *                             instance.
       * @return                     The token's corresponding
       *                             string value.
       */
      private String getStrValueFromTokenObj(Object obj1) {
    	  
    	  String result = null;
    	  
    	  if (obj1 instanceof XString) {
    		  result = "'" + obj1.toString() + "'";	 
    	  }
    	  else if (obj1 instanceof XNumber) {
    		  result = ((XNumber)obj1).str();	 
    	  }
    	  else {
    		  result = obj1.toString();  
    	  }
    	  
    	  return result;
      }
      
      /**
       * Method definition, to do XPath parse for the 'for', 
       * 'quantified', 'let' expression variable names.
       * 
       * @return                               An XPath expression local variable 
       *                                       name string. 
       * @throws TransformerException
       */
      private String xpathParseLocalVariableName() throws TransformerException {

    	  String result = null;

    	  if (lookahead(':', 1) && !lookahead('=', 2)) {
    		  result = m_token;

    		  nextToken();

    		  consumeExpected(':');

    		  result += ':';
    		  result += m_token;
    	  }
    	  else {
    		  result = m_token;
    	  }
    	  
    	  return result;
      }
      
      /**
       * Method definition, to do XPath parse for an XPath 3.1 function 
       * argument which is a dynamic function call. 
       * 
       * @param opPos                          An XPath current op integer 
       *                                       value.                      
       * @return                               Boolean value true or false
       * @throws TransformerException
       */
      private boolean xpathParseFuncArgDfc(int opPos) throws TransformerException {
    		
    	  boolean result = false;
    	  
    	  StringBuffer strBuff = new StringBuffer();
    	  String str1 = null;

    	  boolean isXPathExprOk = false;

    	  while (m_token != null) {
    		  strBuff.append(m_token + " ");
    		  str1 = (strBuff.toString()).trim();

    		  if (tokenIs(')') && (lookahead(')',1) || lookahead(',',1))) {
    			  consumeExpected(')');

    			  isXPathExprOk = true;

    			  break;
    		  }

    		  nextToken();
    	  }

    	  if (isXPathExprOk) {
    		  appendOp(2, OpCodes.XPath3OpCodes.OP_XPATH3_IDENTITY_EXPR);

    		  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);  

    		  XPath3IdentityExpr xpathIdentityExpr = new XPath3IdentityExpr();        					         					         					 
    		  xpathIdentityExpr.setXpathExprStr(str1);

    		  m_xpathIdentityExprList.add(xpathIdentityExpr);

    		  List<Boolean> funcArgUsedSeq = m_xpathSequenceConsFuncArgs.getIsFuncArgUsedList();
    		  funcArgUsedSeq.add(Boolean.valueOf(false));

    		  m_ops.setOp(opPos + XPathOpMap.MAPINDEX_LENGTH, 
    				                                      m_ops.getOp(XPathOpMap.MAPINDEX_LENGTH) - opPos);

    		  m_isFunctionArgumentParse = false;

    		  result = true; 
    	  }
    	  
    	  return result;
      }
      
      /**
       * Method definition, to check whether an XPath expression conforms, 
       * to XPath 'or' expression type, where XPath expression has braces
       * as delimiters.
       * 
       * i.e, whether an XPath expression is of type ( tokenStr ), ( $var ) 
       * 
       * @return         Boolean value true or false
       */
      private boolean xpathSimpleOrExpr() {

    	  boolean result = false;

    	  ObjectVector tokenQueue = m_ops.getTokenQueue();
    	  int tokenQueueSize = tokenQueue.size();

    	  if (tokenQueueSize == 3) {
    		  String str_x = getStrValueFromTokenObj(tokenQueue.elementAt(0));
    		  String str_y = getStrValueFromTokenObj(tokenQueue.elementAt(2));

    		  if ("(".equals(str_x) && ")".equals(str_y)) {
    			  result = true; 
    		  }
    	  }
    	  else if (tokenQueueSize == 4) {
    		  String str_x = getStrValueFromTokenObj(tokenQueue.elementAt(0));
    		  String str_y = getStrValueFromTokenObj(tokenQueue.elementAt(1));
    		  String str_z = getStrValueFromTokenObj(tokenQueue.elementAt(3));

    		  if ("(".equals(str_x) && "$".equals(str_y) && ")".equals(str_z)) {
    			  result = true; 
    		  }
    	  }

    	  return result;
      }
      
}
