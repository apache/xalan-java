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
package org.apache.xalan.transformer;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.List;
import java.util.Properties;
import java.util.Stack;
import java.util.StringTokenizer;
import java.util.Vector;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.ErrorListener;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.SourceLocator;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.URIResolver;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.sax.SAXResult;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.xalan.extensions.ExtensionsTable;
import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.res.XSLTErrorResources;
import org.apache.xalan.templates.AVT;
import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemAnalyzeString;
import org.apache.xalan.templates.ElemApplyTemplates;
import org.apache.xalan.templates.ElemAssert;
import org.apache.xalan.templates.ElemAttribute;
import org.apache.xalan.templates.ElemAttributeSet;
import org.apache.xalan.templates.ElemCallTemplate;
import org.apache.xalan.templates.ElemCatch;
import org.apache.xalan.templates.ElemCharacterMap;
import org.apache.xalan.templates.ElemChoose;
import org.apache.xalan.templates.ElemComment;
import org.apache.xalan.templates.ElemContextItem;
import org.apache.xalan.templates.ElemCopy;
import org.apache.xalan.templates.ElemCopyOf;
import org.apache.xalan.templates.ElemElement;
import org.apache.xalan.templates.ElemForEach;
import org.apache.xalan.templates.ElemForEachGroup;
import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemGlobalContextItem;
import org.apache.xalan.templates.ElemIf;
import org.apache.xalan.templates.ElemIterate;
import org.apache.xalan.templates.ElemLiteralResult;
import org.apache.xalan.templates.ElemMap;
import org.apache.xalan.templates.ElemMapEntry;
import org.apache.xalan.templates.ElemMatchingSubstring;
import org.apache.xalan.templates.ElemMessage;
import org.apache.xalan.templates.ElemMode;
import org.apache.xalan.templates.ElemNextMatch;
import org.apache.xalan.templates.ElemNonMatchingSubstring;
import org.apache.xalan.templates.ElemNumber;
import org.apache.xalan.templates.ElemOtherwise;
import org.apache.xalan.templates.ElemOutputCharacter;
import org.apache.xalan.templates.ElemPI;
import org.apache.xalan.templates.ElemParam;
import org.apache.xalan.templates.ElemPerformSort;
import org.apache.xalan.templates.ElemSequence;
import org.apache.xalan.templates.ElemSort;
import org.apache.xalan.templates.ElemTemplate;
import org.apache.xalan.templates.ElemTemplateElement;
import org.apache.xalan.templates.ElemText;
import org.apache.xalan.templates.ElemTextLiteral;
import org.apache.xalan.templates.ElemTry;
import org.apache.xalan.templates.ElemValueOf;
import org.apache.xalan.templates.ElemVariable;
import org.apache.xalan.templates.ElemWhen;
import org.apache.xalan.templates.ElemWithParam;
import org.apache.xalan.templates.OutputProperties;
import org.apache.xalan.templates.Stylesheet;
import org.apache.xalan.templates.StylesheetComposed;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.TemplateList;
import org.apache.xalan.templates.TemplateSubPatternAssociation;
import org.apache.xalan.templates.XUnresolvedVariable;
import org.apache.xalan.trace.GenerateEvent;
import org.apache.xalan.trace.TraceManager;
import org.apache.xalan.xslt.schema.XMLSchemaTypeService;
import org.apache.xalan.xslt.util.XslTransformData;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.dtm.DTMManager;
import org.apache.xml.dtm.DTMWSFilter;
import org.apache.xml.serializer.CharacterMapConfig;
import org.apache.xml.serializer.Method;
import org.apache.xml.serializer.SerializationHandler;
import org.apache.xml.serializer.Serializer;
import org.apache.xml.serializer.SerializerBase;
import org.apache.xml.serializer.SerializerFactory;
import org.apache.xml.serializer.ToSAXHandler;
import org.apache.xml.serializer.ToTextStream;
import org.apache.xml.serializer.ToXMLSAXHandler;
import org.apache.xml.utils.BoolStack;
import org.apache.xml.utils.DOMBuilder;
import org.apache.xml.utils.NodeVector;
import org.apache.xml.utils.ObjectPool;
import org.apache.xml.utils.ObjectStack;
import org.apache.xml.utils.QName;
import org.apache.xml.utils.SAXSourceLocator;
import org.apache.xml.utils.ThreadControllerWrapper;
import org.apache.xpath.Arg;
import org.apache.xpath.Expression;
import org.apache.xpath.ExtensionsProvider;
import org.apache.xpath.VariableStack;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.compiler.SharedLexerState;
import org.apache.xpath.composite.XPathSequenceType;
import org.apache.xpath.composite.XPathSequenceTypeSupport;
import org.apache.xpath.functions.FuncNumber;
import org.apache.xpath.functions.XSL3ConstructorOrExtensionFunction;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNodeSetForDOM;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XRTreeFrag;
import org.apache.xpath.objects.XString;
import org.apache.xpath.operations.XPathOperator;
import org.apache.xpath.patterns.StepPattern;
import org.apache.xpath.patterns.UnionPattern;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.Attributes;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;
import org.xml.sax.ext.DeclHandler;
import org.xml.sax.ext.LexicalHandler;

import xml.xpath31.processor.types.XSString;

/**
 * This class implements the {@link javax.xml.transform.Transformer} interface, 
 * and is primary representation of an XSL transformation implementation.
 * 
 * @xsl.usage advanced
 */
public class TransformerImpl extends Transformer implements Runnable, DTMWSFilter, ExtensionsProvider, 
                                                                                                 org.apache.xml.serializer.SerializerTrace
{

  // Synch object to gaurd against setting values from an 
  // XML TrAX interface or reentry while the transform is going on.

  private Boolean m_reentryGuard = Boolean.TRUE;

  /**
   * This is null unless we own the stream.
   */
  private java.io.FileOutputStream m_outputStream = null;

  /**
   * True if the parser events should be on the main thread,
   * false if not.  Experemental.  Can not be set right now.
   */
  private boolean m_parserEventsOnMain = true;

  /** The thread that the transformer is running on. */
  private Thread m_transformThread;

  /** The base URL of the source tree. */
  private String m_urlOfSource = null;
  
  /** The absolute URI string value of an XSL stylesheet. */
  private String m_uriStrOfXslStylesheet = null;

  /** The Result object at the start of the transform, if any. */
  private Result m_outputTarget = null;

  /**
   * The output format object set by the user. May be null.
   */
  private OutputProperties m_outputFormat;


  /**
   * The content handler for the source input tree.
   */
  ContentHandler m_inputContentHandler;

  /**
   * The content handler for the result tree.
   */
  private ContentHandler m_outputContentHandler = null;

  //  /*
  //   * Use member variable to store param variables as they're
  //   * being created, use member variable so we don't
  //   * have to create a new vector every time.
  //   */
  //  private Vector m_newVars = new Vector();

  /** The JAXP Document Builder, mainly to create Result Tree Fragments. */
  DocumentBuilder m_docBuilder = null;

  /**
   * A pool of ResultTreeHandlers, for serialization of a subtree to text.
   *  Please note that each of these also holds onto a Text Serializer.  
   */
  private ObjectPool m_textResultHandlerObjectPool =
    new ObjectPool(ToTextStream.class);

  /**
   * Related to m_textResultHandlerObjectPool, this is a pool of
   * StringWriters, which are passed to the Text Serializers.
   * (I'm not sure if this is really needed any more.  -sb)      
   */
  private ObjectPool m_stringWriterObjectPool =
    new ObjectPool(StringWriter.class);

  /**
   * A static text format object, which can be used over and
   * over to create the text serializers.    
   */
  private OutputProperties m_textformat = new OutputProperties(Method.TEXT);

  // Commenteded out in response to problem reported by 
  // Nicola Brown <Nicola.Brown@jacobsrimell.com>
  //  /**
  //   * Flag to let us know if an exception should be reported inside the 
  //   * postExceptionFromThread method.  This is needed if the transform is 
  //   * being generated from SAX events, and thus there is no central place 
  //   * to report the exception from.  (An exception is usually picked up in 
  //   * the main thread from the transform thread in {@link #transform(Source source)} 
  //   * from {@link #getExceptionThrown()}. )
  //   */
  //  private boolean m_reportInPostExceptionFromThread = false;

  /**
   * A node vector used as a stack to track the current
   * ElemTemplateElement.  Needed for the
   * org.apache.xalan.transformer.TransformState interface,
   * so a tool can discover the calling template. Note the use of an array 
   * for this limits the recursion depth to 4K.
   */
  ObjectStack m_currentTemplateElements 
      = new ObjectStack(XPathContext.RECURSIONLIMIT);
  
  /** The top of the currentTemplateElements stack. */
  //int m_currentTemplateElementsTop = 0;

  /**
   * A node vector used as a stack to track the current
   * ElemTemplate that was matched.
   * Needed for the
   * org.apache.xalan.transformer.TransformState interface,
   * so a tool can discover the matched template
   */
  Stack m_currentMatchTemplates = new Stack();

  /**
   * A node vector used as a stack to track the current
   * node that was matched.
   * Needed for the
   * org.apache.xalan.transformer.TransformState interface,
   * so a tool can discover the matched
   * node. 
   */
  NodeVector m_currentMatchedNodes = new NodeVector();

  /**
   * The root of a linked set of stylesheets.
   */
  private StylesheetRoot m_stylesheetRoot = null;

  /**
   * If this is set to true, do not warn about pattern
   * match conflicts.
   */
  private boolean m_quietConflictWarnings = true;

  /**
   * The liason to the XML parser, so the XSL processor
   * can handle included files, and the like, and do the
   * initial parse of the XSL document.
   */
  private XPathContext m_xcontext;

  /**
   * Object to guard agains infinite recursion when
   * doing queries.
   */
  private StackGuard m_stackGuard;

  /**
   * Output handler to bottleneck SAX events.
   */
  private SerializationHandler m_serializationHandler;  

  /** The key manager, which manages xsl:keys. */
  private KeyManager m_keyManager = new KeyManager();

  /**
   * Stack for the purposes of flagging infinite recursion with
   * attribute sets.
   */
  Stack m_attrSetStack = null;

  /**
   * The table of counters for xsl:number support.
   * @see ElemNumber
   */
  CountersTable m_countersTable = null;

  /**
   * Is > 0 when we're processing a for-each.
   */
  BoolStack m_currentTemplateRuleIsNull = new BoolStack();

  /**
   * Keeps track of the result delivered by any EXSLT <code>func:result</code>
   * instruction that has been executed for the currently active EXSLT
   * <code>func:function</code>
   */
  ObjectStack m_currentFuncResult = new ObjectStack();
  
  /**
   * The message manager, which manages error messages, warning
   * messages, and other types of message events.   
   */
  private MsgMgr m_msgMgr;

  /**
   * The flag for the setting of the optimize feature;
   * This flag should have the same value as the FEATURE_OPTIMIZE feature
   * which is set by the TransformerFactory.setAttribut() method before a
   * Transformer is created
   */    
  private boolean m_optimizer = true;

  /**
   * The flag for the setting of the incremental feature;
   * This flag should have the same value as the FEATURE_INCREMENTAL feature
   * which is set by the TransformerFactory.setAttribut() method before a
   * Transformer is created
   */    
  private boolean m_incremental = false;

  /**
   * The flag for the setting of the source_location feature;
   * This flag should have the same value as the FEATURE_SOURCE_LOCATION feature
   * which is set by the TransformerFactory.setAttribut() method before a
   * Transformer is created
   */  
  private boolean m_source_location = false;
  
  /**
   * An XSL transformation's initial template name.
   */
  private String m_init_template_name = null;
  
  /**
   * An XSL transformation's initial mode name.
   */
  private String m_init_mode_name = null;
  
  private QName m_init_function_name = null;
    
  /**
   * This is a compile-time flag to turn off calling
   * of trace listeners. Set this to false for optimization purposes.
   */
  private boolean m_debug = false;

  /**
   * The SAX error handler, where errors and warnings are sent.
   */
  private ErrorListener m_errorHandler =
    new org.apache.xml.utils.DefaultErrorHandler(false);

  /**
   * The trace manager.
   */
  private TraceManager m_traceManager = new TraceManager(this);

  /**
   * If the transform thread throws an exception, the exception needs to
   * be stashed away so that the main thread can pass it on to the
   * client. 
   */
  private Exception m_exceptionThrown = null;

  /**
   * The InputSource for the source tree, which is needed if the
   * parse thread is not the main thread, in order for the parse
   * thread's run method to get to the input source.
   * (Delete this if reversing threads is outlawed. -sb)    
   */
  private Source m_xmlSource;

  /**
   * This is needed for support of setSourceTreeDocForThread(Node doc),
   * which must be called in order for the transform thread's run
   * method to obtain the root of the source tree to be transformed.     
   */
  private int m_doc;

  /**
   * If the the transform is on the secondary thread, we
   * need to know when it is done, so we can return.
   */
  private boolean m_isTransformDone = false;

  /** Flag to tell if the tranformer needs to be reset. */
  private boolean m_hasBeenReset = false;

  /** NEEDSDOC Field m_shouldReset          */
  private boolean m_shouldReset = true;
  
  /**
   * A class field, to support xsl:iterate instruction evaluation.
   */
  private boolean m_isXslIterateBreakEvaluated = false;
  
  /**
   * A class field, to support xsl:iterate instruction evaluation.
   */
  private boolean m_isXslIterateOnCompletionActive = false;
  
  /**
   * A class field, to indicate that an XSL transformation's 
   * initial context item is present, or absent. 
   */
  private boolean m_init_ctxt_item_available = false;
  
  /**
   * This Xalan-J transformation property is used, to determine whether 
   * XML Schema validation of XML input document is enabled or not for an
   * XSL transformation instance.
   * 
   * Default value is 'disabled'.
   */
  public static final String XML_VALIDATION_PROPERTY = "http://apache.org/xalan/validation";
  
  /**
   * This Xalan-J transformation property is used, to determine whether 
   * xsl:evaluate instruction's evaluation is enabled or not for an 
   * XSL transformation instance.
   * 
   * Default value is 'disabled'.
   */
  public static final String XSL_EVALUATE_PROPERTY = "http://apache.org/xalan/xslevaluate";
  
  /**
   * When this list object contains a property identification string, 
   * then that means that property is enabled for XSL transformation 
   * with Xalan-J.
   */
  private List<String> m_enabledPropertyList = new ArrayList<String>(); 
  
  private List<ElemWithParam> m_xslWithParamList = new ArrayList<ElemWithParam>();
  
  /**
   * Initial context node handle for XSL transformation, when
   * XSL transformation is initiated via an XSL stylesheet function.
   */
  private int m_docNode = DTM.NULL;

  /**
   * NEEDSDOC Method setShouldReset 
   *
   *
   * NEEDSDOC @param shouldReset
   */
  public void setShouldReset(boolean shouldReset)
  {
    m_shouldReset = shouldReset;
  }

  /**
   * A stack of current template modes.
   */
  private Stack m_modes = new Stack();
  
  /**
   * Reference to javax.xml.transform.Source object instance, 
   * that is used for an XSL transformation.
   */
  private Source m_source;
  
  /**
   * This object instance, contains XSL transformation's result,
   * when an XSL stylesheet contains one or more xsl:message 
   * instructions. This object instance, doesn't contain result
   * of xsl:message instructions, but preserves XSL transform's 
   * output order.
   * 
   * An XSL transform's xsl:message instruction results are
   * available within an xdm sequence object XslTransformData.m_xsl_message_rSeq.
   */
  private XNodeSetForDOM m_xsl_transform_result_with_message = null;

  //==========================================================
  // SECTION: Constructor
  //==========================================================

  /**
   * Construct a TransformerImpl.
   *
   * @param stylesheet The root of the stylesheet tree.
   */
  public TransformerImpl(StylesheetRoot stylesheet)
   // throws javax.xml.transform.TransformerException    
  {
    m_optimizer = stylesheet.getOptimizer();
    m_incremental = stylesheet.getIncremental();
    m_source_location = stylesheet.getSource_location();
    m_init_template_name = stylesheet.getInitTemplateName();
    m_init_function_name = stylesheet.getInitFunctionName();
    m_init_mode_name = stylesheet.getInitModeName();
    setStylesheet(stylesheet);
    XPathContext xPath = new XPathContext(this);
    xPath.setIncremental(m_incremental);
    xPath.getDTMManager().setIncremental(m_incremental);
    xPath.setSource_location(m_source_location);
    xPath.getDTMManager().setSource_location(m_source_location);
    
    if (stylesheet.isSecureProcessing())
      xPath.setSecureProcessing(true);
    
    xPath.setBaseURLOfSource(m_urlOfSource);
    
    setXPathContext(xPath);
    getXPathContext().setNamespaceContext(stylesheet);    
    m_stackGuard = new StackGuard(this);    
  }
  
  // ================ ExtensionsTable ===================

  /**
   * The table of ExtensionHandlers.
   */
  private ExtensionsTable m_extensionsTable = null;

  /**
   * Get the extensions table object. 
   *
   * @return The extensions table.
   */
  public ExtensionsTable getExtensionsTable()
  {
    return m_extensionsTable;
  }

  /**
   * If the stylesheet contains extensions, set the extensions table object.
   *
   *
   * @param sroot The stylesheet.
   * @throws javax.xml.transform.TransformerException
   */
  void setExtensionsTable(StylesheetRoot sroot)
       throws javax.xml.transform.TransformerException
  {
    try
    {
      if (sroot.getExtensions() != null)
        //only load extensions if secureProcessing is disabled
        if (!sroot.isSecureProcessing())
            m_extensionsTable = new ExtensionsTable(sroot);
    }
    catch (javax.xml.transform.TransformerException te)
    {te.printStackTrace();}
  }
  
  //== Implementation of the XPath ExtensionsProvider interface.
  
  public boolean functionAvailable(String ns, String funcName)
          throws javax.xml.transform.TransformerException
  {
    return getExtensionsTable().functionAvailable(ns, funcName);
  }
  
  public boolean elementAvailable(String ns, String elemName)
          throws javax.xml.transform.TransformerException
  {
	  boolean result = false;
	  
	  ExtensionsTable extTable = getExtensionsTable();
	  if (extTable != null) {
		 result = extTable.elementAvailable(ns, elemName);
	  }
	  
      return result;   
  }
   
  public Object extFunction(String ns, String funcName, 
                            Vector argVec, Object methodKey)
            throws javax.xml.transform.TransformerException
  {
    return getExtensionsTable().extFunction(ns, funcName, 
                                        argVec, methodKey,
                                        getXPathContext().getExpressionContext());   
  }

  public Object extFunction(XSL3ConstructorOrExtensionFunction extFunction, Vector argVec)
            throws javax.xml.transform.TransformerException
  {
    return getExtensionsTable().extFunction(extFunction, argVec,
                                            getXPathContext().getExpressionContext(), this);   
  }
  
  //=========================

  /**
   * Reset TransformerImpl object instance's state. This needs 
   * to be called after a process() call is invoked, if the 
   * processor is to be used again.
   */
  public void reset()
  {

    if (!m_hasBeenReset && m_shouldReset)
    {
      m_hasBeenReset = true;

      if (this.m_outputStream != null)
      {
        try
        {
          m_outputStream.close();
        }
        catch (java.io.IOException ioe){}
      }

      m_outputStream = null;

      // I need to look more carefully at which of these really
      // needs to be reset.
      m_countersTable = null;

      m_xcontext.reset();
      
      m_xcontext.getVarStack().reset();
      resetUserParameters();
      

      m_currentTemplateElements.removeAllElements();     
      m_currentMatchTemplates.removeAllElements();
      m_currentMatchedNodes.removeAllElements();
      
      m_serializationHandler = null;      
      m_outputTarget = null;
      m_keyManager = new KeyManager();
      m_attrSetStack = null;
      m_countersTable = null;
      m_currentTemplateRuleIsNull = new BoolStack();
      m_xmlSource = null;
      m_doc = DTM.NULL;
      m_isTransformDone = false;
      m_transformThread = null;

      // m_inputContentHandler = null;
      // For now, reset the document cache each time.
      m_xcontext.getSourceTreeManager().reset();
    }
    
    XslTransformData.reset();
    SharedLexerState.reset();
  }

  /**
   * <code>getProperty</code> returns the current setting of the
   * property described by the <code>property</code> argument.
   *
   * @param property a <code>String</code> value
   * @return a <code>boolean</code> value
   */
  public boolean getProperty(String property)
  {	  
	  return m_enabledPropertyList.contains(property);	  
  }

  /**
   * Set a runtime property for this <code>TransformerImpl</code>.
   *
   * @param property a <code>String</code> value
   * @param value an <code>Object</code> value
   */
  public void setProperty(String property, Object value) throws TransformerException
  {
	  if (XML_VALIDATION_PROPERTY.equals(property) || XSL_EVALUATE_PROPERTY.equals(property)) {
		 if (value instanceof Boolean) {
			if (((Boolean)value).booleanValue() && !m_enabledPropertyList.contains(property)) {
			   m_enabledPropertyList.add(property);
			}
			else {
			   m_enabledPropertyList.remove(property);
			}
		 }
		 else {
			throw new TransformerException("An " + property + " property value can only be boolean."); 
		 }
	  }
	  else {
		  throw new TransformerException("The property " + property + " is not recognized.");
	  }
  }

  // ========= Transformer Interface Implementation ==========

  /**
   * Get true if the parser events should be on the main thread,
   * false if not.  Experimental.  Can not be set right now.
   *
   * @return true if the parser events should be on the main thread,
   * false if not.
   * @xsl.usage experimental
   */
  public boolean isParserEventsOnMain()
  {
    return m_parserEventsOnMain;
  }

  /**
   * Get the thread that the transform process is on.
   *
   * @return The thread that the transform process is on, or null.
   * @xsl.usage internal
   */
  public Thread getTransformThread()
  {
    return m_transformThread;
  }

  /**
   * Get the thread that the transform process is on.
   *
   * @param t The transform thread, may be null.
   * @xsl.usage internal
   */
  public void setTransformThread(Thread t)
  {
    m_transformThread = t;
  }

  /** NEEDSDOC Field m_hasTransformThreadErrorCatcher          */
  private boolean m_hasTransformThreadErrorCatcher = false;

  /**
   * Return true if the transform was initiated from the transform method,
   * otherwise it was probably done from a pure parse events.
   *
   * NEEDSDOC ($objectName$) @return
   */
  public boolean hasTransformThreadErrorCatcher()
  {
    return m_hasTransformThreadErrorCatcher;
  }
        
        /**
   * Process the source tree to SAX parse events.
   * @param source  The input for the source tree.
   *
   * @throws TransformerException
   */
  public void transform(Source source) throws TransformerException
  {
    transform(source, true); 
  }

  /**
   * Process the source tree to SAX parse events.
   * @param source  The input for the source tree.
   * @param shouldRelease  Flag indicating whether to release DTMManager.
   *
   * @throws TransformerException
   */
  public void transform(Source source, boolean shouldRelease) throws TransformerException
  {
	  
	m_source = source;
	
	/**
	 * Before starting doing an XSL transformation, check whether for every
	 * xsl:template instruction having 'match' attribute, within a stylesheet 
	 * if xsl:template instruction's XPath match pattern has one or more predicates 
	 * with XSL stylesheet function call references, the corresponding xsl:function 
	 * definition is present within the stylesheet. This check emits an exception 
	 * on first occurrence of an error for this requirement. 
	 */	
	try {
		TemplateList templList = m_stylesheetRoot.getTemplateListComposed();
		TemplateSubPatternAssociation templatePatternAssoc = templList.getWildCardPatterns();
		
		while (templatePatternAssoc != null) {
			StepPattern stepPattern = templatePatternAssoc.getStepPattern();
			Expression[] predicateArr = stepPattern.getPredicates();
			
			if (predicateArr != null) {
				for (int idx = 0; idx < predicateArr.length; idx++) {
					Expression xpathExpr = predicateArr[idx];
					checkXslFunctionDeclaration(xpathExpr, templList);				
				}	
			}		

			// Iterate to the next item of TemplateSubPatternAssociation 
			// linked list. 
			templatePatternAssoc = templatePatternAssoc.getNext();
		}
	}
	catch (TransformerException ex) {
		m_errorHandler.fatalError(ex);
		
		return;
	}
	
	updateXPathDefaultNamespace(m_stylesheetRoot, m_stylesheetRoot.getXpathDefaultNamespace());
	
	updateExpandTextAttrValue(m_stylesheetRoot, m_stylesheetRoot.getExpandText());
	
	validateXslGlobalContextItemInstr();

    try
    {            	
      if (getXPathContext().getNamespaceContext() == null){
    	 getXPathContext().setNamespaceContext(getStylesheet());
      }
            
      // Populate XPath 3.1 static context with XML Schema in-scope
      // type, element and attribute information.
      
      XMLSchemaTypeService.populateXSLAllInScopeSchemaInformation(m_stylesheetRoot, getXPathContext());
    
      String base = null;
      
      if (source != null) {
         base = source.getSystemId();
         
         XslTransformData.m_xmlSystemId = base; 
      }
      
      // If no systemID of the source, use the base of the stylesheet.
      if (null == base)
      {
        base = m_stylesheetRoot.getBaseIdentifier();
      }            

      // As a last resort, use the current user dir.
      if (null == base)
      {
        String currentDir = "";
        try {
          currentDir = System.getProperty("user.dir");
        }
        catch (SecurityException se) {}// user.dir not accessible from applet
              
        if (currentDir.startsWith(java.io.File.separator))
          base = "file://" + currentDir;
        else
          base = "file:///" + currentDir;
        
        base = base + java.io.File.separatorChar
               + source.getClass().getName();
      }
      
      setBaseURLOfSource(base);
      DTMManager mgr = m_xcontext.getDTMManager();
      /*
       * According to JAXP1.2, new SAXSource()/StreamSource()
       * should create an empty input tree, with a default root node. 
       * new DOMSource()creates an empty document using DocumentBuilder.
       * newDocument(); Use DocumentBuilder.newDocument() for all 3 situations,
       * since there is no clear spec. how to create an empty tree when
       * both SAXSource() and StreamSource() are used.
       */
      if ((source instanceof StreamSource && source.getSystemId()==null &&
         ((StreamSource)source).getInputStream()==null &&
         ((StreamSource)source).getReader()==null)||
         (source instanceof SAXSource &&
         ((SAXSource)source).getInputSource()==null &&
         ((SAXSource)source).getXMLReader()==null )||
         (source instanceof DOMSource && ((DOMSource)source).getNode()==null)){
        try {
          System.setProperty(Constants.XML_DOCUMENT_BUILDER_FACTORY_KEY, Constants.XML_DOCUMENT_BUILDER_FACTORY_VALUE);
        	
          DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
          DocumentBuilder builder = dbf.newDocumentBuilder();
          
          String systemID = source.getSystemId();
          source = new DOMSource(builder.newDocument());

          // Copy system ID from original, empty Source to new Source
          if (systemID != null) {
            source.setSystemId(systemID);
          }
        } catch (ParserConfigurationException e) {
          fatalError(e);
        }           
      }
      
      DTM dtm = null;            
      
      if (source != null) {
        dtm = mgr.getDTM(source, false, this, true, true);
        dtm.setDocumentBaseURI(base);
        
        m_docNode = dtm.getDocument();
      }
      
      boolean hardDelete = true;  // %REVIEW% I have to think about this. -sb

      try
      {
    	  // NOTE: This will work because this is _NOT_ a shared DTM, and thus has
    	  // only a single Document node. If it could ever be an RTF or other
    	  // shared DTM, look at dtm.getDocumentRoot(nodeHandle).
    	  
    	  OutputProperties outputProperties = m_stylesheetRoot.getOutputComposed();
    	  
    	  if (XslTransformData.m_xsl_message_rSeq != null) {
    		 // Do not emit XML declaration to output, if an XSL 
    		 // stylesheet contains one or more xsl:message instructions.
		     outputProperties.setProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
    	  }
    	  
    	  String static_base_uri = m_stylesheetRoot.getBaseIdentifier();
    	  
    	  getXPathContext().setStaticBaseUri(static_base_uri);

    	  if (source != null) {
    		  // Validate an XML input document, if validation parameter is set 
    		  // on the transformer.
    		  
    		  if (m_enabledPropertyList.contains(XML_VALIDATION_PROPERTY)) { 
    			  m_stylesheetRoot.validateXmlInputDoc(base);
    		  }    		      		      		  
    		  
    		  this.transformNode(dtm.getDocument());
    	  }
    	  else if ((m_init_template_name != null) || (m_init_mode_name != null) || (m_init_function_name != null)) {
    		  /**
    		   * An XSL stylesheet 'initial template', 'mode' name or 'initial function' is 
    		   * available, but XSL transformation initial context node is not available.
    		   */
    		  
    		  this.transformNode(DTM.NULL);
    	  }

    	  final Writer writer = m_serializationHandler.getWriter();

    	  String osName = System.getProperty("os.name");
    	  String newLineSeq = null;
		  if (osName.startsWith("Windows")) {
			  newLineSeq = "\r\n"; 
		  }
		  else {
			  newLineSeq = "\n";
		  }
    	  
    	  if ((XslTransformData.m_xsl_message_rSeq != null) && ((XslTransformData.m_xsl_message_rSeq).size() > 0)) {    		  
    		  ResultSequence rSeq = XslTransformData.m_xsl_message_rSeq;
    		  int rSeqLength = rSeq.size();
    		  for (int idx = 0; idx < rSeqLength; idx++) {
    			  XSString xsString = (XSString)(rSeq.item(idx));
    			  String strValue = null;
    			  if (((XObject)xsString).isUseStrictValue()) {
    			     strValue = xsString.stringValue();
    			  }
    			  else {
    				 strValue = ((xsString.stringValue()).trim());
    			  }
    			  
    			  if (writer != null) {
    				  try {
    					  writer.write(strValue + newLineSeq);
    				  }
    				  catch (IOException ex) {
    					  throw new SAXException(ex);	
    				  }
    			  }
    			  else {
    				  m_serializationHandler.processingInstruction(javax.xml.transform.Result.
    						                                                                 PI_DISABLE_OUTPUT_ESCAPING, "");
    				  XString xString = new XString(strValue + newLineSeq);
    				  xString.dispatchCharactersEvents(m_serializationHandler);
    				  m_serializationHandler.processingInstruction(javax.xml.transform.Result.
    						                                                                 PI_DISABLE_OUTPUT_ESCAPING, "");
    			  }
    		  }
    		  
    		  String xslTransformMethod = outputProperties.getProperty(OutputKeys.METHOD);

    		  if ((org.apache.xml.serializer.Method.XML).equals(xslTransformMethod)) {
    			  Properties xslOutputProps = m_stylesheetRoot.getOutputProperties();
    			  Object version = xslOutputProps.get("version");
    			  Object encoding = xslOutputProps.get("encoding");
    			  Object standalone = xslOutputProps.get("standalone");
    			  String versionStr = (version != null) ? (String)version : "1.0";
    			  String encodingStr = (encoding != null) ? (String)encoding : "UTF-8";    		  
    			  String standaloneStr = null;
    			  if (standalone != null) {
    				  standaloneStr = " standalone=\"" + (String)standalone + "\""; 
    			  }
    			  else {
    				  standaloneStr = "";
    			  }

    			  StringBuffer strBuff = new StringBuffer();

    			  strBuff.append("<?xml version=\"");
    			  strBuff.append(versionStr);
    			  strBuff.append("\" encoding=\"");
    			  strBuff.append(encodingStr);
    			  strBuff.append('\"');
    			  strBuff.append(standaloneStr);
    			  strBuff.append("?>");

    			  m_serializationHandler.processingInstruction(javax.xml.transform.Result.
    					                                                                 PI_DISABLE_OUTPUT_ESCAPING, "");
    			  XString xString = new XString(strBuff.toString() + newLineSeq);
    			  xString.dispatchCharactersEvents(m_serializationHandler);
    			  m_serializationHandler.processingInstruction(javax.xml.transform.Result.
    					                                                                PI_DISABLE_OUTPUT_ESCAPING, "");
    		  }
    	  }

    	  if (m_xsl_transform_result_with_message != null) {    		      		      		  
    		  int resultNodeHandle = m_xsl_transform_result_with_message.asNode(m_xcontext);
    		  XMLNodeCursorImpl xmlNodeCursorImpl = new XMLNodeCursorImpl(resultNodeHandle, m_xcontext); 

    		  ElemCopyOf.copyOfActionOnNodeSet(xmlNodeCursorImpl, this, m_serializationHandler, m_xcontext);  
    	  }
      }
      finally
      {   	
    	  m_init_mode_name = null;
    	  
    	  XslTransformData.m_xsl_message_rSeq = null;

    	  if (shouldRelease && (dtm != null)) {
    		  mgr.release(dtm, hardDelete);
    	  }                
      }

      // Kick off the parse.  When the ContentHandler gets 
      // the startDocument event, it will call transformNode( node ).
      // reader.parse( xmlSource );
      // This has to be done to catch exceptions thrown from 
      // the transform thread spawned by the STree handler.
      Exception e = getExceptionThrown();

      if (null != e)
      {
        if (e instanceof javax.xml.transform.TransformerException)
        {
          throw (javax.xml.transform.TransformerException) e;
        }
        else if (e instanceof org.apache.xml.utils.WrappedRuntimeException)
        {
          fatalError(
              ((org.apache.xml.utils.WrappedRuntimeException) e).getException());
        }
        else
        {
          throw new javax.xml.transform.TransformerException(e);
        }
      }
      else if (null != m_serializationHandler)
      {
        m_serializationHandler.endDocument();
      }
    }
    catch (org.apache.xml.utils.WrappedRuntimeException wre)
    {
      Throwable throwable = wre.getException();

      while (throwable
             instanceof org.apache.xml.utils.WrappedRuntimeException)
      {
        throwable =
          ((org.apache.xml.utils.WrappedRuntimeException) throwable).getException();
      }

      fatalError(throwable);
    }

    // Patch attributed to David Eisenberg <david@catcode.com>
    catch (org.xml.sax.SAXParseException spe)
    {
      fatalError(spe);
    }
    catch (org.xml.sax.SAXException se)
    {
      m_errorHandler.fatalError(new TransformerException(se));
    }
    finally
    {
      m_hasTransformThreadErrorCatcher = false;

      reset();
    }
  }

  /**
   * Method definition, to do few static validations for 
   * xsl:global-context-item instruction.
   * 
   * @throws TransformerException
   */
  private void validateXslGlobalContextItemInstr() throws TransformerException {
	
	  ElemTemplateElement elemTemplateElement = m_stylesheetRoot.getFirstChildElem();

	  while (elemTemplateElement != null) {
		  if (elemTemplateElement instanceof ElemGlobalContextItem) {
			  ElemGlobalContextItem elemGlobalContextItem = (ElemGlobalContextItem)elemTemplateElement;			  			  			  			  
			  try {
				  elemGlobalContextItem.execute(this);
			  }
			  catch (TransformerException ex) {
				  throw new TransformerException(ex.getMessage(), elemGlobalContextItem);    
			  }

			  break;
		  }

		  elemTemplateElement = elemTemplateElement.getNextSiblingElem();
	  }
  }

  private void fatalError(Throwable throwable) throws TransformerException
  {
	  if (throwable instanceof org.xml.sax.SAXParseException)
		  m_errorHandler.fatalError(new TransformerException(throwable.getMessage(),new SAXSourceLocator((org.xml.sax.SAXParseException)throwable)));
	  else
		  m_errorHandler.fatalError(new TransformerException(throwable));

  }

  /**
   * Get the base URL of the source.
   *
   * @return The base URL of the source tree, or null.
   */
  public String getBaseURLOfSource()
  {
    return m_urlOfSource;
  }

  /**
   * Set the base URL of the source.
   *
   * @param baseUrl           Represents base URL of the source tree
   */
  public void setBaseURLOfSource(String baseUrl)
  {
    m_urlOfSource = baseUrl;
  }

  /**
   * Get the original output target.
   *
   * @return The Result object used to kick of the transform or null.
   */
  public Result getOutputTarget()
  {
    return m_outputTarget;
  }

  /**
   * Set the original output target.  This is useful when using a SAX transform and
   * supplying a ContentHandler or when the URI of the output target should
   * not be the same as the systemID of the original output target.
   *
   *
   * NEEDSDOC @param outputTarget
   */
  public void setOutputTarget(Result outputTarget)
  {
    m_outputTarget = outputTarget;
  }

  /**
   * Get an output property that is in effect for the
   * transformation.  The property specified may be a property
   * that was set with setOutputProperty, or it may be a
   * property specified in the stylesheet.
   *
   * NEEDSDOC @param qnameString
   *
   * @return The string value of the output property, or null
   * if no property was found.
   *
   * @throws IllegalArgumentException If the property is not supported.
   *
   * @see javax.xml.transform.OutputKeys
   */
  public String getOutputProperty(String qnameString)
          throws IllegalArgumentException
  {

    String value = null;
    OutputProperties props = getOutputFormat();

    value = props.getProperty(qnameString);

    if (null == value)
    {
      if (!OutputProperties.isLegalPropertyKey(qnameString))
        throw new IllegalArgumentException(XSLMessages.createMessage(XSLTErrorResources.ER_OUTPUT_PROPERTY_NOT_RECOGNIZED, new Object[]{qnameString})); //"output property not recognized: "
                                           //+ qnameString);
    }

    return value;
  }

  /**
   * Get the value of a property, without using the default properties.  This
   * can be used to test if a property has been explicitly set by the stylesheet
   * or user.
   *
   * NEEDSDOC @param qnameString
   *
   * @return The value of the property, or null if not found.
   *
   * @throws IllegalArgumentException If the property is not supported,
   * and is not namespaced.
   */
  public String getOutputPropertyNoDefault(String qnameString)
          throws IllegalArgumentException
  {

    String value = null;
    OutputProperties props = getOutputFormat();

    value = (String) props.getProperties().get(qnameString);

    if (null == value)
    {
      if (!OutputProperties.isLegalPropertyKey(qnameString))
        throw new IllegalArgumentException(XSLMessages.createMessage(XSLTErrorResources.ER_OUTPUT_PROPERTY_NOT_RECOGNIZED, new Object[]{qnameString})); //"output property not recognized: "
                                          // + qnameString);
    }

    return value;
  }

  /**
   * This method is used to set or override the value
   * of the effective xsl:output attribute values
   * specified in the stylesheet.
   * <p>
   * The recognized standard output properties are:
   * <ul>
   * <li>cdata-section-elements
   * <li>doctype-system
   * <li>doctype-public
   * <li>indent
   * <li>media-type
   * <li>method
   * <li>omit-xml-declaration
   * <li>standalone
   * <li>version
   * </ul>
   * <p>
   * For example:
   * <pre>
   *   tran.setOutputProperty("standalone", "yes");
   * </pre>
   * <p>
   * In the case of the cdata-section-elements property,
   * the value should be a whitespace separated list of
   * element names.  The element name is the local name
   * of the element, if it is in no namespace, or, the URI
   * in braces followed immediately by the local name
   * if the element is in that namespace. For example: 
   * <pre>
   * tran.setOutputProperty(
   *   "cdata-section-elements", 
   *   "elem1 {http://example.uri}elem2 elem3");
   * </pre>
   * <p>
   * The recognized Xalan extension elements are: 
   * <ul>
   * <li>content-handler
   * <li>entities
   * <li>indent-amount
   * <li>line-separator
   * <li>omit-meta-tag
   * <li>use-url-escaping
   * </ul>
   * <p>
   * These must be in the extension namespace of
   * "http://xml.apache.org/xalan".  This is accomplished
   * by putting the namespace URI in braces before the 
   * property name, for example:
   * <pre>
   *   tran.setOutputProperty(
   *     "{http://xml.apache.org/xalan}line-separator" ,
   *     "\n");
   * </pre> 
   *
   * @param name The property name.
   * @param value The requested value for the property.
   * @throws IllegalArgumentException if the property name is not legal.
   */
  public void setOutputProperty(String name, String value)
          throws IllegalArgumentException
  {

    synchronized (m_reentryGuard) {
    	// Get the output format that was set by the user, otherwise get the 
    	// output format from the stylesheet.
    	if (m_outputFormat == null)
    	{
    		m_outputFormat = (OutputProperties) getStylesheet().getOutputComposed().clone();
    	}

    	if (!OutputProperties.isLegalPropertyKey(name))
    		throw new IllegalArgumentException(XSLMessages.createMessage(XSLTErrorResources.ER_OUTPUT_PROPERTY_NOT_RECOGNIZED, new Object[]{name})); //"output property not recognized: "
    	//+ name);

    	m_outputFormat.setProperty(name, value);
    }
  }

  /**
   * Set the output properties for the transformation.  These
   * properties will override properties set in the templates
   * with xsl:output.
   *
   * <p>If argument to this function is null, any properties
   * previously set will be removed.</p>
   *
   * @param oformat A set of output properties that will be
   * used to override any of the same properties in effect
   * for the transformation.
   *
   * @see javax.xml.transform.OutputKeys
   * @see java.util.Properties
   *
   * @throws IllegalArgumentException if any of the argument keys are not
   * recognized and are not namespace qualified.   
   */
  public void setOutputProperties(Properties oformat) throws IllegalArgumentException
  {

    synchronized (m_reentryGuard) {    	
    	if (oformat != null)
    	{
    		// See if an *explicit* method was set
    		String method = (String) oformat.get(OutputKeys.METHOD);

    		if (null != method)
    			m_outputFormat = new OutputProperties(method);
    		else if (m_outputFormat==null)
    			m_outputFormat = new OutputProperties();

    		m_outputFormat.copyFrom(oformat);
    		// copyFrom does not set properties that have been already set, so 
    		// this must be called after, which is a bit in the reverse from 
    		// what one might think.
    		m_outputFormat.copyFrom(m_stylesheetRoot.getOutputProperties());
    	}
    	else {
    		// if oformat is null JAXP says that any props previously set are removed
    		// and we are to revert back to those in the templates object (i.e. Stylesheet).
    		m_outputFormat = null;
    	}
    }
  }

  /**
   * Get a copy of the output properties for the transformation.  These
   * properties will override properties set in the templates
   * with xsl:output.
   *
   * <p>Note that mutation of the Properties object returned will not
   * effect the properties that the transformation contains.</p>
   *
   * @return  A copy of the set of output properties in effect
   * for the next transformation.
   *
   * NEEDSDOC ($objectName$) @return
   */
  public Properties getOutputProperties()
  {
    return (Properties) getOutputFormat().getProperties().clone();
  }

    /**
     * Create a result ContentHandler from a Result object, based
     * on the current OutputProperties.
     *
     * @param outputTarget Where the transform result should go,
     * should not be null.
     *
     * @return A valid ContentHandler that will create the
     * result tree when it is fed SAX events.
     *
     * @throws TransformerException
     */
    public SerializationHandler createSerializationHandler(Result outputTarget)
            throws TransformerException
    {
       SerializationHandler xoh =
        createSerializationHandler(outputTarget, getOutputFormat());
       return xoh;
    }

    /**
     * Create a ContentHandler from a Result object and an OutputProperties.
     *
     * @param outputTarget Where the transform result should go,
     * should not be null.
     * @param format The OutputProperties object that will contain
     * instructions on how to serialize the output.
     *
     * @return A valid ContentHandler that will create the
     * result tree when it is fed SAX events.
     *
     * @throws TransformerException
     */
    public SerializationHandler createSerializationHandler(
            Result outputTarget, OutputProperties format)
              throws TransformerException
    {

      SerializationHandler xoh;

      // If the Result object contains a Node, then create
      // a ContentHandler that will add nodes to the input node.
      org.w3c.dom.Node outputNode = null;

      if (outputTarget instanceof DOMResult)
      {
        outputNode = ((DOMResult) outputTarget).getNode();
        org.w3c.dom.Node nextSibling = ((DOMResult)outputTarget).getNextSibling();

        org.w3c.dom.Document doc;
        short type;

        if (null != outputNode)
        {
          type = outputNode.getNodeType();
          doc = (org.w3c.dom.Node.DOCUMENT_NODE == type)
                ? (org.w3c.dom.Document) outputNode
                : outputNode.getOwnerDocument();
        }
        else
        {
          boolean isSecureProcessing = m_stylesheetRoot.isSecureProcessing();
          doc = org.apache.xml.utils.DOMHelper.createDocument(isSecureProcessing);
          outputNode = doc;
          type = outputNode.getNodeType();

          ((DOMResult) outputTarget).setNode(outputNode);
        }

        DOMBuilder handler =
          (org.w3c.dom.Node.DOCUMENT_FRAGMENT_NODE == type)
          ? new DOMBuilder(doc, (org.w3c.dom.DocumentFragment) outputNode)
          : new DOMBuilder(doc, outputNode);
        
        if (nextSibling != null)
          handler.setNextSibling(nextSibling);
        
          String encoding = format.getProperty(OutputKeys.ENCODING);
          xoh = new ToXMLSAXHandler(handler, (LexicalHandler)handler, encoding);
      }
      else if (outputTarget instanceof SAXResult)
      {
        ContentHandler handler = ((SAXResult) outputTarget).getHandler();
        
        if (null == handler)
           throw new IllegalArgumentException(
             "handler can not be null for a SAXResult"); 
             
        LexicalHandler lexHandler;
        if (handler instanceof LexicalHandler)     
            lexHandler = (LexicalHandler)  handler;
        else
            lexHandler = null;
            
        String encoding = format.getProperty(OutputKeys.ENCODING);         

        ToXMLSAXHandler toXMLSAXHandler = new ToXMLSAXHandler(handler, lexHandler, encoding);
        toXMLSAXHandler.setShouldOutputNSAttr(false);
        xoh = toXMLSAXHandler;   


        String publicID = format.getProperty(OutputKeys.DOCTYPE_PUBLIC); 
        String systemID = format.getProperty(OutputKeys.DOCTYPE_SYSTEM); 
        if (systemID != null)
            xoh.setDoctypeSystem(systemID);
        if (publicID != null)
            xoh.setDoctypePublic(publicID);
        
        if (handler instanceof TransformerClient) {
            XalanTransformState state = new XalanTransformState();
            ((TransformerClient)handler).setTransformState(state);
            ((ToSAXHandler)xoh).setTransformState(state);
        }

 
      }

      // Otherwise, create a ContentHandler that will serialize the
      // result tree to either a stream or a writer.
      else if (outputTarget instanceof StreamResult)
      {
        StreamResult sresult = (StreamResult) outputTarget;

        try
        {
          SerializationHandler serializer =
            (SerializationHandler) SerializerFactory.getSerializer(format.getProperties());

          if (null != sresult.getWriter())
            serializer.setWriter(sresult.getWriter());
          else if (null != sresult.getOutputStream())
            serializer.setOutputStream(sresult.getOutputStream());
          else if (null != sresult.getSystemId())
          {
            String fileURL = sresult.getSystemId();

            if (fileURL.startsWith("file:///"))
            {
              if (fileURL.substring(8).indexOf(":") >0)
                fileURL = fileURL.substring(8);
              else
                fileURL = fileURL.substring(7);
            }
            else if (fileURL.startsWith("file:/"))
            {
                if (fileURL.substring(6).indexOf(":") >0)
                    fileURL = fileURL.substring(6);
                  else
                    fileURL = fileURL.substring(5);            	
            }

            m_outputStream = new java.io.FileOutputStream(fileURL);

            serializer.setOutputStream(m_outputStream);
            
            xoh = serializer;
          }
          else
            throw new TransformerException(XSLMessages.createMessage(XSLTErrorResources.ER_NO_OUTPUT_SPECIFIED, null)); //"No output specified!");

          // handler = serializer.asContentHandler();

        //  this.setSerializer(serializer);

          xoh = serializer;  
        }
//        catch (UnsupportedEncodingException uee)
//        {
//          throw new TransformerException(uee);
//        }
        catch (IOException ioe)
        {
          throw new TransformerException(ioe);
        }
      }
      else
      {
        throw new TransformerException(XSLMessages.createMessage(XSLTErrorResources.ER_CANNOT_TRANSFORM_TO_RESULT_TYPE, new Object[]{outputTarget.getClass().getName()})); //"Can't transform to a Result of type "
                                       //+ outputTarget.getClass().getName()
                                       //+ "!");
      }
      
      // before we forget, lets make the created handler hold a reference
      // to the current TransformImpl object
      xoh.setTransformer(this);

      SourceLocator srcLocator = getStylesheet();
      xoh.setSourceLocator(srcLocator);
      
      String method = format.getProperty(OutputKeys.METHOD);
      xoh.setOutputMethod(method);
      
      return xoh;
   
    }
        
        /**
   * Process the source tree to the output result.
   * @param xmlSource  The input for the source tree.
   * @param outputTarget The output source target.
   *
   * @throws TransformerException
   */
  public void transform(Source xmlSource, Result outputTarget)
          throws TransformerException
  {
    transform(xmlSource, outputTarget, true);
  }

  /**
   * Process the source tree to the output result.
   * @param xmlSource  The input for the source tree.
   * @param outputTarget The output source target.
   * @param shouldRelease  Flag indicating whether to release DTMManager. 
   *
   * @throws TransformerException
   */
  public void transform(Source xmlSource, Result outputTarget, boolean shouldRelease)
          throws TransformerException
  {
	m_source = xmlSource;
	  
    synchronized (m_reentryGuard)
    {
    	SerializationHandler xoh = createSerializationHandler(outputTarget);
    	this.setSerializationHandler(xoh);        

    	m_outputTarget = outputTarget;

    	transform(xmlSource, shouldRelease);
    }
  }

  /**
   * Process the source node to the output result, if the
   * processor supports the "http://xml.org/trax/features/dom/input"
   * feature.
   * %REVIEW% Do we need a Node version of this?
   * @param node  The input source node, which can be any valid DTM node.
   * @param outputTarget The output source target.
   *
   * @throws TransformerException
   */
  public void transformNode(int node, Result outputTarget)
          throws TransformerException
  {
    

    SerializationHandler xoh = createSerializationHandler(outputTarget);
    this.setSerializationHandler(xoh);

    m_outputTarget = outputTarget;

    transformNode(node);
  }

  /**
   * Process the source node to the output result, if the
   * processor supports the "http://xml.org/trax/features/dom/input"
   * feature.
   * %REVIEW% Do we need a Node version of this?
   * @param node  The input source node, which can be any valid DTM node.
   *
   * @throws TransformerException
   */
  public void transformNode(int node) throws TransformerException
  {
    //dml
    setExtensionsTable(getStylesheet());
    // Make sure we're not writing to the same output content handler.
    synchronized (m_serializationHandler)
    {
      m_hasBeenReset = false;
      
      XPathContext xctxt = getXPathContext();
      DTM dtm = xctxt.getDTM(node);

      try
      {
        pushGlobalVars(node);

        // ==========
        // Give the top-level templates a chance to pass information into 
        // the context (this is mainly for setting up tables for extensions).
        StylesheetRoot stylesheet = this.getStylesheet();
        int n = stylesheet.getGlobalImportCount();

        for (int i = 0; i < n; i++)
        {
          StylesheetComposed imported = stylesheet.getGlobalImport(i);
          int includedCount = imported.getIncludeCountComposed();

          for (int j = -1; j < includedCount; j++)
          {
            Stylesheet included = imported.getIncludeComposed(j);

            included.runtimeInit(this);

            for (ElemTemplateElement child = included.getFirstChildElem();
                                                                        child != null; child = child.getNextSiblingElem())
            {
              child.runtimeInit(this);
            }
          }
        }

        DTMCursorIterator dtmIter = new org.apache.xpath.axes.SelfIteratorNoPredicate();
        
        dtmIter.setRoot(node, xctxt);
        xctxt.pushContextNodeList(dtmIter);
        
        try
        {
          this.applyTemplateToNode(null, null, node);
        }
        finally
        {
          xctxt.popContextNodeList();
        }

        if (null != m_serializationHandler)
        {
          m_serializationHandler.endDocument();
        }
      }
      catch (Exception se)
      {

        // System.out.println(Thread.currentThread().getName()+" threw an exception! "
        //                   +se.getMessage());
        // If an exception was thrown, we need to make sure that any waiting 
        // handlers can terminate, which I guess is best done by sending 
        // an endDocument.
        
        // SAXSourceLocator
        while (se instanceof org.apache.xml.utils.WrappedRuntimeException)
        {
          Exception e = ((org.apache.xml.utils.WrappedRuntimeException)se).getException();
          if (null != e)
            se = e;
        }
        
        if (null != m_serializationHandler)
        {
          try
          {
            if (se instanceof org.xml.sax.SAXParseException)
              m_serializationHandler.fatalError((org.xml.sax.SAXParseException)se);
            else if (se instanceof TransformerException)
            {
              TransformerException te = ((TransformerException)se);
              SAXSourceLocator sl = new SAXSourceLocator( te.getLocator() );
              m_serializationHandler.fatalError(new org.xml.sax.SAXParseException(te.getMessage(), sl, te)); 
            }
            else
            {
              m_serializationHandler.fatalError(new org.xml.sax.SAXParseException(se.getMessage(), new SAXSourceLocator(), se)); 
            }             
          }
          catch (Exception e){}
        }        
        
        if (se instanceof TransformerException)
        {
          m_errorHandler.fatalError((TransformerException)se);
        }
        else if (se instanceof org.xml.sax.SAXParseException)
        {
          m_errorHandler.fatalError(new TransformerException(se.getMessage(), 
                      new SAXSourceLocator((org.xml.sax.SAXParseException)se), 
                      se));
        }
        else
        {
          m_errorHandler.fatalError(new TransformerException(se));
        }        
      }
    }
  }

  /**
   * Get a SAX2 ContentHandler for the input.
   *
   * @return A valid ContentHandler, which should never be null, as
   * long as getFeature("http://xml.org/trax/features/sax/input")
   * returns true.
   */
  public ContentHandler getInputContentHandler()
  {
    return getInputContentHandler(false);
  }

  /**
   * Get a SAX2 ContentHandler for the input.
   *
   * @param doDocFrag true if a DocumentFragment should be created as
   * the root, rather than a Document.
   *
   * @return A valid ContentHandler, which should never be null, as
   * long as getFeature("http://xml.org/trax/features/sax/input")
   * returns true.
   */
  public ContentHandler getInputContentHandler(boolean doDocFrag)
  {

    if (null == m_inputContentHandler)
    {
      m_inputContentHandler = new TransformerHandlerImpl(this, doDocFrag,
              															m_urlOfSource);
    }

    return m_inputContentHandler;
  }

  /**
   * Get a SAX2 DeclHandler for the input.
   * @return A valid DeclHandler, which should never be null, as
   * long as getFeature("http://xml.org/trax/features/sax/input")
   * returns true.
   */
  public DeclHandler getInputDeclHandler()
  {

    if (m_inputContentHandler instanceof DeclHandler)
      return (DeclHandler) m_inputContentHandler;
    else
      return null;
  }

  /**
   * Get a SAX2 LexicalHandler for the input.
   * @return A valid LexicalHandler, which should never be null, as
   * long as getFeature("http://xml.org/trax/features/sax/input")
   * returns true.
   */
  public LexicalHandler getInputLexicalHandler()
  {

    if (m_inputContentHandler instanceof LexicalHandler)
      return (LexicalHandler) m_inputContentHandler;
    else
      return null;
  }

  /**
   * Set the output properties for the transformation.  These
   * properties will override properties set in the templates
   * with xsl:output.
   *
   * @param oformat A valid OutputProperties object (which will
   * not be mutated), or null.
   */
  public void setOutputFormat(OutputProperties oformat)
  {
    m_outputFormat = oformat;
  }

  /**
   * Get the output properties used for the transformation.
   *
   * @return the output format that was set by the user,
   * otherwise the output format from the stylesheet.
   */
  public OutputProperties getOutputFormat()
  {

    // Get the output format that was set by the user, otherwise get the 
    // output format from the stylesheet.
    OutputProperties format = (null == m_outputFormat)
                              ? getStylesheet().getOutputComposed()
                              : m_outputFormat;

    return format;
  }

  /**
   * Set a parameter for the templates.
   * 
   * @param name The name of the parameter.
   * @param namespace The namespace of the parameter.
   * @param value The value object. This can be any valid Java object,
   *              and it's up to XSL processor to provide the proper
   *              coercion (i.e, type conversion) to the object, or 
   *              simply pass it on for use in extensions.
   */
  public void setParameter(String name, String namespace, Object value)
  {

    VariableStack varstack = getXPathContext().getVarStack();
    QName qname = new QName(namespace, name);
    XObject xobject = XObject.create(value, getXPathContext());
    
    StylesheetRoot sroot = m_stylesheetRoot;
    Vector vars = sroot.getVariablesAndParamsComposed();
    int i = vars.size();
    while (--i >= 0)
    {
      ElemVariable variable = (ElemVariable)vars.elementAt(i);
      if (variable.getXSLToken() == Constants.ELEMNAME_PARAMVARIABLE && 
         variable.getName().equals(qname))
      {    	  
          varstack.setGlobalVariable(i, xobject);
      }
    }
  }

  /** NEEDSDOC Field m_userParams          */
  Vector m_userParams;

  /**
   * Set a parameter for the transformation.
   *
   * @param name The name of the parameter,
   *             which may have a namespace URI.
   * @param value The value object.  This can be any valid Java object
   * -- it's up to the processor to provide the proper
   * coersion to the object, or simply pass it on for use
   * in extensions.
   */
  public void setParameter(String name, Object value)
  {
    
    if (value == null) {
      throw new IllegalArgumentException(XSLMessages.createMessage(XSLTErrorResources.ER_INVALID_SET_PARAM_VALUE, new Object[]{name}));
    }    

    StringTokenizer tokenizer = new StringTokenizer(name, "{}", false);

    try
    {

      // The first string might be the namespace, or it might be 
      // the local name, if the namespace is null.
      String s1 = tokenizer.nextToken();
      String s2 = tokenizer.hasMoreTokens() ? tokenizer.nextToken() : null;

      if (null == m_userParams)
        m_userParams = new Vector();

      if (null == s2)
      {
        replaceOrPushUserParam(new QName(s1), XObject.create(value, getXPathContext()));
        setParameter(s1, null, value);
      }
      else
      {
        replaceOrPushUserParam(new QName(s1, s2), XObject.create(value, getXPathContext()));
        setParameter(s2, s1, value);
      }
    }
    catch (java.util.NoSuchElementException nsee)
    {

      // Should throw some sort of an error.
    }
  }

  /**
   * NEEDSDOC Method replaceOrPushUserParam 
   *
   *
   * NEEDSDOC @param qname
   * NEEDSDOC @param xval
   */
  private void replaceOrPushUserParam(QName qname, XObject xval)
  {

    int n = m_userParams.size();

    for (int i = n - 1; i >= 0; i--)
    {
      Arg arg = (Arg) m_userParams.elementAt(i);

      if (arg.getQName().equals(qname))
      {
        m_userParams.setElementAt(new Arg(qname, xval, true), i);

        return;
      }
    }

    m_userParams.addElement(new Arg(qname, xval, true));
  }

  /**
   * Get a parameter that was explicitly set with setParameter
   * or setParameters.
   *
   *
   * NEEDSDOC @param name
   * @return A parameter that has been set with setParameter
   * or setParameters,
   * *not* all the xsl:params on the stylesheet (which require
   * a transformation Source to be evaluated).
   */
  public Object getParameter(String name)
  {

    try
    {

      // VariableStack varstack = getXPathContext().getVarStack();
      // The first string might be the namespace, or it might be 
      // the local name, if the namespace is null.
      QName qname = QName.getQNameFromString(name);

      if (null == m_userParams)
        return null;

      int n = m_userParams.size();

      for (int i = n - 1; i >= 0; i--)
      {
        Arg arg = (Arg) m_userParams.elementAt(i);

        if (arg.getQName().equals(qname))
        {
          return arg.getVal().object();
        }
      }

      return null;
    }
    catch (java.util.NoSuchElementException nsee)
    {

      // Should throw some sort of an error.
      return null;
    }
  }
  
  /**
   * Reset parameters that the user specified for the transformation.
   * Called during transformer.reset() after we have cleared the 
   * variable stack. We need to make sure that user params are
   * reset so that the transformer object can be reused. 
   */
  private void resetUserParameters()
  {

    try
    {
      
      if (null == m_userParams)
        return;

      int n = m_userParams.size();
      for (int i = n - 1; i >= 0; i--)
      {
        Arg arg = (Arg) m_userParams.elementAt(i);
        QName name = arg.getQName();
        // The first string might be the namespace, or it might be 
        // the local name, if the namespace is null.
        String s1 = name.getNamespace();
        String s2 = name.getLocalPart();

        setParameter(s2, s1, arg.getVal().object());
        
      }
      
    }
    catch (java.util.NoSuchElementException nsee)
    {
      // Should throw some sort of an error.
      
    }
  }

  /**
   * Set a bag of parameters for the transformation. Note that
   * these will not be additive, they will replace the existing
   * set of parameters.
   *
   * NEEDSDOC @param params
   */
  public void setParameters(Properties params)
  {

    clearParameters();

    Enumeration names = params.propertyNames();

    while (names.hasMoreElements())
    {
      String name = params.getProperty((String) names.nextElement());
      StringTokenizer tokenizer = new StringTokenizer(name, "{}", false);

      try
      {

        // The first string might be the namespace, or it might be 
        // the local name, if the namespace is null.
        String s1 = tokenizer.nextToken();
        String s2 = tokenizer.hasMoreTokens() ? tokenizer.nextToken() : null;

        if (null == s2)
          setParameter(s1, null, params.getProperty(name));
        else
          setParameter(s2, s1, params.getProperty(name));
      }
      catch (java.util.NoSuchElementException nsee)
      {

        // Should throw some sort of an error.
      }
    }
  }

  /**
   * Reset the parameters to a null list.
   */
  public void clearParameters()
  {

    synchronized (m_reentryGuard)
    {
    	VariableStack varstack = new VariableStack();

    	m_xcontext.setVarStack(varstack);

    	m_userParams = null;
    }
  }


  /**
   * Internal -- push the global variables from the Stylesheet onto
   * the context's runtime variable stack.
   * <p>If we encounter a variable
   * that is already defined in the variable stack, we ignore it.  This
   * is because the second variable definition will be at a lower import
   * precedence.  Presumably, global"variables at the same import precedence
   * with the same name will have been caught during the recompose process.
   * <p>However, if we encounter a parameter that is already defined in the
   * variable stack, we need to see if this is a parameter whose value was
   * supplied by a setParameter call.  If so, we need to "receive" the one
   * already in the stack, ignoring this one.  If it is just an earlier
   * xsl:param or xsl:variable definition, we ignore it using the same
   * reasoning as explained above for the variable.
   *
   * @param contextNode The root of the source tree, can't be null.
   *
   * @throws TransformerException
   */
  protected void pushGlobalVars(int contextNode) throws TransformerException
  {

    XPathContext xctxt = m_xcontext;
    VariableStack vs = xctxt.getVarStack();
    StylesheetRoot sr = getStylesheet();
    Vector vars = sr.getVariablesAndParamsComposed();
    
    int i = vars.size();
    vs.link(i);

    while (--i >= 0)
    {
      ElemVariable v = (ElemVariable) vars.elementAt(i);

      // XObject xobj = v.getValue(this, contextNode);
      XObject xobj = new XUnresolvedVariable(v, contextNode, this,
                                     vs.getStackFrame(), 0, true);
      
      if (null == vs.elementAt(i))                               
        vs.setGlobalVariable(i, xobj);
    }

  }

  /**
   * Set an object that will be used to resolve URIs used in
   * document(), etc.
   * @param resolver An object that implements the URIResolver interface,
   * or null.
   */
  public void setURIResolver(URIResolver resolver)
  {

    synchronized (m_reentryGuard)
    {
    	m_xcontext.getSourceTreeManager().setURIResolver(resolver);
    }
  }

  /**
   * Get an object that will be used to resolve URIs used in
   * document(), etc.
   *
   * @return An object that implements the URIResolver interface,
   * or null.
   */
  public URIResolver getURIResolver()
  {
    return m_xcontext.getSourceTreeManager().getURIResolver();
  }

  // ======== End Transformer Implementation ========  

  /**
   * Set the content event handler.
   *
   * NEEDSDOC @param handler
   * @throws java.lang.NullPointerException If the handler
   *            is null.
   * @see org.xml.sax.XMLReader#setContentHandler
   */
  public void setContentHandler(ContentHandler handler)
  {

    if (handler == null)
    {
      throw new NullPointerException(XSLMessages.createMessage(XSLTErrorResources.ER_NULL_CONTENT_HANDLER, null)); //"Null content handler");
    }
    else
    {
      m_outputContentHandler = handler;

      if (null == m_serializationHandler)
      {
        ToXMLSAXHandler h = new ToXMLSAXHandler();
        h.setContentHandler(handler);
        h.setTransformer(this);
        
        m_serializationHandler = h;
      }
      else
        m_serializationHandler.setContentHandler(handler);
    }
  }

  /**
   * Get the content event handler.
   *
   * @return The current content handler, or null if none was set.
   * @see org.xml.sax.XMLReader#getContentHandler
   */
  public ContentHandler getContentHandler()
  {
    return m_outputContentHandler;
  }

  /**
   * Given a stylesheet element, create a result tree fragment from it's
   * contents. The fragment will be built within the shared RTF DTM system
   * used as a variable stack.
   * @param templateParent The template element that holds the fragment.
   * @return the NodeHandle for the root node of the resulting RTF.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  public int transformToRTF(ElemTemplateElement templateParent)
          throws TransformerException
  {
    // Retrieve a DTM to contain the RTF. At this writing, this may be a
    // multi-document DTM (SAX2RTFDTM).
    DTM dtmFrag = m_xcontext.getRTFDTM();
    return transformToRTF(templateParent,dtmFrag);
  }
  
  /**
   * Given a stylesheet element, create a result tree fragment from it's
   * contents. The fragment will also use the shared DTM system, but will
   * obtain its space from the global variable pool rather than the dynamic
   * variable stack. This allows late binding of XUnresolvedVariables without
   * the risk that their content will be discarded when the variable stack
   * is popped.
   * 
   * @param templateParent The template element that holds the fragment.
   * @return the NodeHandle for the root node of the resulting RTF.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  public int transformToGlobalRTF(ElemTemplateElement templateParent)
          throws TransformerException
  {
    // Retrieve a DTM to contain the RTF. At this writing, this may be a
    // multi-document DTM (SAX2RTFDTM).
    DTM dtmFrag = m_xcontext.getGlobalRTFDTM();
    return transformToRTF(templateParent,dtmFrag);
  }
  
  /**
   * Method to get xsl:function or xsl:template's evaluation result.
   */
  public Object transformToGlobalRTFXslFunctionOrTemplate(ElemTemplateElement templateParent) throws TransformerException {
	  Object result = null;
	  
	  DTM dtmFrag = m_xcontext.getGlobalRTFDTM();
	  result = transformToRTFXslFunctionOrTemplate(templateParent, dtmFrag);
	  
	  return result;
  }
  
  /**
   * Given a stylesheet element, create a result tree fragment from it's
   * contents.
   * @param templateParent The template element that holds the fragment.
   * @param dtmFrag The DTM to write the RTF into
   * @return the NodeHandle for the root node of the resulting RTF.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  private int transformToRTF(ElemTemplateElement templateParent,DTM dtmFrag)
          throws TransformerException
  {

    XPathContext xctxt = m_xcontext;
    
    ContentHandler rtfHandler = dtmFrag.getContentHandler();

    // Obtain the ResultTreeFrag's root node.
    // NOTE: In SAX2RTFDTM, this value isn't available until after
    // the startDocument has been issued, so assignment has been moved
    // down a bit in the code.
    int resultFragment; // not yet reliably = dtmFrag.getDocument();

    // Save the current result tree handler.
    SerializationHandler savedRTreeHandler = this.m_serializationHandler;
 

    // And make a new handler for the RTF.
    ToSAXHandler h = new ToXMLSAXHandler();
    h.setContentHandler(rtfHandler);
    h.setTransformer(this);
    
    // Replace the old handler (which was already saved)
    m_serializationHandler = h;
 
    // use local variable for the current handler
    SerializationHandler rth = m_serializationHandler;

    try
    {
      rth.startDocument();
      
      // startDocument is "bottlenecked" in RTH. We need it acted upon immediately,
      // to set the DTM's state as in-progress, so that if the xsl:variable's body causes
      // further RTF activity we can keep that from bashing this DTM.
      rth.flushPending(); 
 
      try
      {

        // Do the transformation of the child elements.
        executeChildTemplates(templateParent, true);

        // Make sure everything is flushed!
        rth.flushPending();
        
        // Get the document ID. May not exist until the RTH has not only
        // received, but flushed, the startDocument, and may be invalid
        // again after the document has been closed (still debating that)
        // ... so waiting until just before the end seems simplest/safest. 
	    resultFragment = dtmFrag.getDocument();      
      }
      finally
      {
        rth.endDocument();
      }
    }
    catch (org.xml.sax.SAXException se)
    {
      throw new TransformerException(se);
    }
    finally
    {

      // Restore the previous result tree handler.
      this.m_serializationHandler = savedRTreeHandler;
    }

    return resultFragment;
  }
  
  /**
   * Method to get xsl:function or xsl:template's evaluation result.
   */
  private Object transformToRTFXslFunctionOrTemplate(ElemTemplateElement templateParent, 
		                                             DTM dtmFrag) throws TransformerException {

	  Object result = null;

	  ContentHandler rtfHandler = dtmFrag.getContentHandler();

	  int resultFragment;

	  // Save the current result tree handler
	  SerializationHandler savedRTreeHandler = this.m_serializationHandler;

	  // And make a new handler for the RTF
	  ToSAXHandler h = new ToXMLSAXHandler();
	  h.setContentHandler(rtfHandler);
	  h.setTransformer(this);

	  // Replace the old handler (which was already saved)
	  m_serializationHandler = h;

	  // Use local variable for the current handler
	  SerializationHandler rth = m_serializationHandler;

	  try {
		  rth.startDocument();

		  rth.flushPending(); 

		  try {
			  // Do the transformation of the child elements
			  result = executeChildTemplatesXslFunction(templateParent, true);

			  rth.flushPending();

			  // Get the document ID
			  if (result == null) { 
				  resultFragment = dtmFrag.getDocument();
				  result = Integer.valueOf(resultFragment);
			  }
		  }
		  finally {
			  rth.endDocument();
		  }
	  }
	  catch (org.xml.sax.SAXException se) {
		  throw new TransformerException(se);
	  }
	  finally {
		  // Restore the previous result tree handler
		  this.m_serializationHandler = savedRTreeHandler;
	  }

	  return result;
  }

  /**
   * Get the StringWriter pool, so that StringWriter
   * objects may be reused.
   *
   * @return The string writer pool, not null.
   * @xsl.usage internal
   */
  public ObjectPool getStringWriterPool()
  {
    return m_stringWriterObjectPool;
  }

  /**
   * Take the contents of a template element, process it, and
   * convert it to a string.
   *
   * @param elem The parent element whose children will be output
   * as a string.
   *
   * @return The stringized result of executing the elements children.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  public String transformToString(ElemTemplateElement elem)
          throws TransformerException
  {
    ElemTemplateElement firstChild = elem.getFirstChildElem();
    if (null == firstChild)
      return "";
    if (elem.hasTextLitOnly() && m_optimizer)
    {
      return ((ElemTextLiteral)firstChild).getNodeValue();
    }

    // Save the current result tree handler.
    SerializationHandler savedRTreeHandler = this.m_serializationHandler;

    // Create a Serializer object that will handle the SAX events 
    // and build the ResultTreeFrag nodes.
    StringWriter sw = (StringWriter) m_stringWriterObjectPool.getInstance();

    m_serializationHandler =
        (ToTextStream) m_textResultHandlerObjectPool.getInstance();

      if (null == m_serializationHandler)
      {
        // if we didn't get one from the pool, go make a new one

        
        Serializer serializer = org.apache.xml.serializer.SerializerFactory.getSerializer(
            m_textformat.getProperties());
        m_serializationHandler = (SerializationHandler) serializer;
      } 

        m_serializationHandler.setTransformer(this);
        m_serializationHandler.setWriter(sw);
 
 
    String result;

    try
    {
        /* Don't call startDocument, the SerializationHandler  will
         * generate its own internal startDocument call anyways
         */
      // this.m_serializationHandler.startDocument();

      // Do the transformation of the child elements.
      executeChildTemplates(elem, true);
        this.m_serializationHandler.endDocument();

      result = sw.toString();
    }
    catch (org.xml.sax.SAXException se)
    {
      throw new TransformerException(se);
    }
    finally
    {
      sw.getBuffer().setLength(0);

      try
      {
        sw.close();
      }
      catch (Exception ioe){}

      m_stringWriterObjectPool.freeInstance(sw);
      m_serializationHandler.reset();
      m_textResultHandlerObjectPool.freeInstance(m_serializationHandler);

      // Restore the previous result tree handler.
      m_serializationHandler = savedRTreeHandler;
    }

    return result;
  }

  /**
   * Given an element and mode, find the corresponding
   * template and process the contents.
   *
   * @param xslInstruction The calling element.
   * @param template The template to use if xsl:for-each, current template for apply-imports, or null.
   * @param child The source context node.
   * @throws TransformerException
   * @return true if applied a template, false if not.
   * @xsl.usage advanced
   */
  public boolean applyTemplateToNode(ElemTemplateElement xslInstruction,  // xsl:apply-templates or xsl:for-each
                                     ElemTemplate template, int child)
                                             throws TransformerException
  {	  	  

    DTM dtm = m_xcontext.getDTM(child);
    short nodeType = DTM.ROOT_NODE;
    
    if (dtm != null) {
       nodeType = dtm.getNodeType(child);
    }
    
    boolean isDefaultTextRule = false;
    boolean isApplyImports = false;
    
    String initTemplateName = m_stylesheetRoot.getInitTemplateName();
    
    QName initFunctionName = m_stylesheetRoot.getInitFunctionName();
    
    isApplyImports = ((xslInstruction == null)
                                ? false
                                : xslInstruction.getXSLToken()
                                  == Constants.ELEMNAME_APPLY_IMPORTS);        

    if ((template == null) || isApplyImports)
    {
      int maxImportLevel, endImportLevel=0;

      if (isApplyImports)
      {
        maxImportLevel =
          template.getStylesheetComposed().getImportCountComposed() - 1;
        endImportLevel =
          template.getStylesheetComposed().getEndImportCountComposed();
      }
      else
      {
        maxImportLevel = -1;
      }

      // If we're trying an xsl:apply-imports at the top level (ie there are no
      // imported stylesheets), we need to indicate that there is no matching template.
      // The above logic will calculate a maxImportLevel of -1 which indicates
      // that we should find any template.  This is because a value of -1 for
      // maxImportLevel has a special meaning.  But we don't want that.
      // We want to match -no- templates. See bugzilla bug 1170.
      if (isApplyImports && (maxImportLevel == -1))
      {
        template = null;
      }
      else
      {
        // Find the XSL template that is the best match for the 
        // element.        
        XPathContext xctxt = m_xcontext;
        
        final int sourceNode = xctxt.getCurrentNode();

        try
        {
          xctxt.pushNamespaceContext(xslInstruction);
          
          if (initTemplateName != null) {        	         	 
        	 QName initTemplateQName = null;         	 
        	 
        	 if ((Constants.XSL_INITIAL_TEMPLATE_DEFAULT_NAME).equals(initTemplateName)) {
        		 initTemplateQName = new QName(Constants.S_XSLNAMESPACEURL, "initial-template"); 
        	 }
        	 else {        		         		 
        		 int a = initTemplateName.indexOf('{');
        		 int b = initTemplateName.indexOf('}');
        		 
        		 if ((a != -1) && (b != -1) && (a < b)) {
        			String nsUri = initTemplateName.substring(a + 1, b);
        			String prefix = initTemplateName.substring(b + 1);
        			
        			initTemplateQName = new QName(nsUri, prefix);
        		 }
        		 else {
        			initTemplateQName = new QName(initTemplateName); 
        		 }
        	 }
        	 
             template = m_stylesheetRoot.getTemplateComposed(initTemplateQName);
             
             if (template != null) {
            	 m_xcontext.pushNamespaceContext(template);
            	 pushElemTemplateElement(template);
                 m_xcontext.pushCurrentNode(child);
                 pushPairCurrentMatched(template, child);
                 
            	 ElemParam[] elemParamArr = template.getElemParamArray();
            	 
            	 if (elemParamArr != null) {
            		 int size1 = elemParamArr.length;

            		 for (int idx = 0; idx < size1; idx++) {
            			 ElemParam elemParam = elemParamArr[idx];

            			 if (elemParam.getRequiredDeclared()) {
            				 if (elemParam.getRequired()) {
            					throw new TransformerException("XTDE0700 : An XSL stylesheet initial named template cannot specify "
            							                                                                           + "a parameter with "
            							                                                                           + "required='yes'.", template);
            				 }
            			 }
            		 }
            	 }            	             	 
                                                                  	                	
                 if (((Stylesheet)m_stylesheetRoot).isXslPackage()) {
                	 String xslTemplateVisibility = template.getVisibility();
                	 
                	 if (!Constants.ATTRVAL_PUBLIC.equals(xslTemplateVisibility)) {
                		 throw new TransformerException("XTDE0040 : An XSL stylesheet initial template attribute \"visibility\"'s "
                		 		                                                                             + "value is not 'public'. This must be "
                		 		                                                                             + "true for XSL template declarations within XSL 'package' element.", template); 
                	 }
                 }                                                  
                 
                 DTMCursorIterator cnl = new org.apache.xpath.NodeSetDTM(child, m_xcontext.getDTMManager());
                 m_xcontext.pushContextNodeList(cnl);
                 
                 m_xcontext.setSAXLocator(template);
           	     m_xcontext.getVarStack().link(template.m_frameSize);
           	     
           	     XPath useWhenExpr = template.getUseWhen();           	     
           	     
           	     if (useWhenExpr != null) { 
           	    	 boolean result1 = ((ElemTemplateElement)template).isXPathExpressionStatic(useWhenExpr.getExpression());
           	    	 
           	    	 if (result1) {
           	    		 XObject xObj = useWhenExpr.execute(xctxt, sourceNode, xctxt.getNamespaceContext());           	    	 
           	    		 
           	    		 if (xObj.bool()) {
           	    			 if (XslTransformData.m_xsl_message_rSeq == null) {
           	    				 // An XSL stylesheet doesn't contain xsl:message
           	    				 // instruction.
           	    				 executeChildTemplates(template, true);
           	    			 }
           	    			 else { 
           	    				 // An XSL stylesheet contains one or more xsl:message
           	    				 // instructions.
           	    				 int rootNodeHandleOfRtf = this.transformToRTF(template);
           	    				 NodeList nodeList = (new XRTreeFrag(rootNodeHandleOfRtf, xctxt, template)).convertToNodeset();    	  
           	    				 m_xsl_transform_result_with_message = new XNodeSetForDOM(nodeList, xctxt);
           	    			 } 
           	    		 }
           	    	 }
           	    	 else {
           	    		 throw new TransformerException("XPST0008 : XSL variables other than XSLT static variables/parameters, cannot be "
           	    				 																									+ "used within XPath static expression.", template);
           	    	 }
           	     }
           	     else {
           	    	 if (XslTransformData.m_xsl_message_rSeq == null) {
           	    		 // An XSL stylesheet doesn't contain xsl:message
           	    		 // instruction.
           	    		 executeChildTemplates(template, true);
           	    	 }
           	    	 else { 
           	    		 // An XSL stylesheet contains one or more xsl:message
           	    		 // instructions.
           	    		 int rootNodeHandleOfRtf = this.transformToRTF(template);
           	    		 NodeList nodeList = (new XRTreeFrag(rootNodeHandleOfRtf, xctxt, template)).convertToNodeset();    	  
           	    		 m_xsl_transform_result_with_message = new XNodeSetForDOM(nodeList, xctxt);
           	    	 }
           	     }
           	     
           	     if (m_debug)
           		    getTraceManager().emitTraceEndEvent(template);
           	     
           	     
           	     return true;
             }
             else {
            	 throw new TransformerException("XTDE0040 : An XSL template named '" + initTemplateName + "' doesn't exist."); 
             }                          
          }
          else if (initFunctionName != null) {
        	 try {
        		 xctxt.pushCurrentNode(m_docNode);
        		 
        		 ElemFunction elemFunction = m_stylesheetRoot.getXslFunction(initFunctionName, 0);   // assuming function arity is 0 for now
        		 ResultSequence argSequence = new ResultSequence();
        		 XObject funcResult = elemFunction.evaluateXslFunction(this, argSequence);
        		 ResultSequence seqForResult = new ResultSequence();
        		 seqForResult.add(funcResult);
        		 ElemCopyOf.copyOfActionOnResultSequence(seqForResult, this, m_serializationHandler, xctxt, false, template);
        	 }
        	 catch (TransformerException ex) {
                throw ex;
			 } 
        	 catch (SAXException ex) {
                String errMesg = ex.getMessage();
                SourceLocator srcLocator = xctxt.getSAXLocator();
                throw new TransformerException(errMesg, srcLocator); 
			 }
        	 finally {
        		xctxt.popCurrentNode(); 
        	 }
        	 
        	 return true;
          }
          else {
        	  QName mode = null;        	  
        	  
        	  if (m_init_mode_name != null) {
        		 mode = new QName(m_init_mode_name);
        		 Stylesheet stylesheet = (Stylesheet)m_stylesheetRoot;
        		 
        		 if (stylesheet.isXslPackage() && !Constants.ATTRVAL_UNNAMED_PREFIX.equals(m_init_mode_name)) {
        		    ElemMode elemMode = stylesheet.getElemMode(mode);
        		    String modeVisibility = elemMode.getVisibility();
        		    
        		    if (!Constants.ATTRVAL_PUBLIC.equals(modeVisibility)) {
        		       throw new TransformerException("XTDE0045 : An XSL stylesheet, initial mode must be 'public' "
        		       		                                                                          + "within XSL stylesheet 'package' element.", elemMode);
        		    }
        		 }
        	  }
        	  else {
        	     mode = this.getMode();
        	  }

        	  if (isApplyImports)
        		  template = m_stylesheetRoot.getTemplateComposed(xctxt, child, mode,
        				  															maxImportLevel, endImportLevel, m_quietConflictWarnings, dtm);
        	  else
        		  template = m_stylesheetRoot.getTemplateComposed(xctxt, child, mode,
        				  															m_quietConflictWarnings, dtm);
          }
        }
        finally
        {
        	xctxt.popNamespaceContext();
        	
        	if ((initTemplateName != null) && (template != null)) {        		        	
        		m_xcontext.getVarStack().unlink();        	
        		m_xcontext.popCurrentNode();
        		
        		if (!isApplyImports) {
        			m_xcontext.popContextNodeList();
        		}
        		
        		popCurrentMatched();
        		popElemTemplateElement();
        	}
        }
      }

      // If that didn't locate a node, fall back to a default template rule.
      // See https://www.w3.org/TR/xslt-30/#built-in-rule.
      if (null == template)
      {
        switch (nodeType)
        {
        case DTM.DOCUMENT_FRAGMENT_NODE :
        case DTM.ELEMENT_NODE :
          template = m_stylesheetRoot.getDefaultRule();
          break;
        case DTM.CDATA_SECTION_NODE :
        case DTM.TEXT_NODE :
        case DTM.ATTRIBUTE_NODE :
          template = m_stylesheetRoot.getDefaultTextRule();
          isDefaultTextRule = true;
          break;
        case DTM.DOCUMENT_NODE :
          template = m_stylesheetRoot.getDefaultRootRule();          
          break;
        default :

          // No default rules for processing instructions and the like.
          return false;
        }
      }      
      
    }

    // If we are processing the default text rule, then just clone 
    // the value directly to the result tree.
    try
    {
      pushElemTemplateElement(template);
      m_xcontext.pushCurrentNode(child);
      pushPairCurrentMatched(template, child);
      
      String xslTemplateVisibility = template.getVisibility(); 
      
      if (xslTemplateVisibility != null) {
    	  // Ref : XSLT 3.0 specification, section 6.1 Defining Templates
    	  if (Constants.ATTRVAL_ABSTRACT.equals(xslTemplateVisibility)) {
        	  if (template.getMatch() != null) {
        		 throw new TransformerException("XTTE0505 : An XSL template with attribute \"visibility\"'s value as "
        		 		                                                                             + "'abstract' cannot have an attribute 'match'.", template); 
        	  }
        	  
        	  ElemTemplateElement elemTemplateElement = template.getFirstChildElem();
        	  while (elemTemplateElement != null) {
        		 if (!((elemTemplateElement instanceof ElemContextItem) || (elemTemplateElement instanceof ElemParam))) {
        			 throw new TransformerException("XTTE0505 : An XSL template with attribute \"visibility\"'s value as "
        			 		                                                                        + "'abstract' cannot have any XSL child elements other "
        			 		                                                                        + "that 'context-item' and 'param'.", template); 
        		 }
        		 
        		 elemTemplateElement = elemTemplateElement.getNextSiblingElem();
        	  }
          }
    	  else if (!(Constants.ATTRVAL_PUBLIC.equals(xslTemplateVisibility) || Constants.ATTRVAL_PRIVATE.equals(xslTemplateVisibility) 
											    		                    || Constants.ATTRVAL_FINAL.equals(xslTemplateVisibility))) {    	  
    	      throw new TransformerException("XTSE0020 : An XSL stylesheet template attribute \"visibility\"'s value "
																					    			  + "is not one of, 'public', "
																					    			  + "'private', 'final', 'abstract'.", template);
    	  }
      }            
      
      if (!isApplyImports) {
          DTMCursorIterator cnl = new org.apache.xpath.NodeSetDTM(child, m_xcontext.getDTMManager());
          m_xcontext.pushContextNodeList(cnl);
      }

      if (isDefaultTextRule)
      {
    	  switch (nodeType)
    	  {
    	  case DTM.CDATA_SECTION_NODE :
    	  case DTM.TEXT_NODE :
    		  ClonerToResultTree.cloneToResultTree(child, nodeType, dtm, 
    				                                                   getResultTreeHandler(), false);
    		  break;
    	  case DTM.ATTRIBUTE_NODE :
    		  dtm.dispatchCharactersEvents(child, getResultTreeHandler(), false);
    		  break;
    	  }
      }
      else
      {
    	  // Emit a trace event for the template.
    	  
    	  if (m_debug)
    		  getTraceManager().emitTraceEvent(template);
    	  // And evaluate the child templates.
    	  // 9/11/00: If template has been compiled, hand off to it
    	  // since much (most? all?) of the processing has been inlined.
    	  // (It would be nice if there was a single entry point that
    	  // worked for both... but the interpretive system works by
    	  // having the Tranformer evaluate the children, while the
    	  // compiled obviously has to run its own code. It's
    	  // also unclear that "execute" is really the right name for
    	  // that entry point.)
    	  m_xcontext.setSAXLocator(template);
    	  m_xcontext.getVarStack().link(template.m_frameSize);
    	  
    	  final int sourceNode = m_xcontext.getCurrentNode();
    	  
    	  XPath useWhenExpr = template.getUseWhen();    	  
    	  if (useWhenExpr != null) {
    		  boolean result1 = ((ElemTemplateElement)template).isXPathExpressionStatic(useWhenExpr.getExpression());
    		  if (result1) {
    			  XObject xObj = useWhenExpr.execute(m_xcontext, sourceNode, m_xcontext.getNamespaceContext());    		  
    			  if (xObj.bool()) {
    				  if (XslTransformData.m_xsl_message_rSeq == null) {
    					  // An XSL stylesheet doesn't contain xsl:message
    					  // instruction.
    					  executeChildTemplates(template, true);
    				  }
    				  else {
    					  // An XSL stylesheet contains one or more xsl:message
    					  // instructions.
    					  int rootNodeHandleOfRtf = this.transformToRTF(template);
    					  NodeList nodeList = (new XRTreeFrag(rootNodeHandleOfRtf, m_xcontext, template)).convertToNodeset();    	  
    					  m_xsl_transform_result_with_message = new XNodeSetForDOM(nodeList, m_xcontext);
    				  } 
    			  }
    		  }
    		  else {
    			  throw new TransformerException("XPST0008 : XSL variables other than XSLT static variables/parameters, cannot be "
                          																										+ "used within XPath static expression.", template);
    		  }
    	  }
    	  else {
    		  if (XslTransformData.m_xsl_message_rSeq == null) {
    			  // An XSL stylesheet doesn't contain xsl:message
    			  // instruction.
    			  executeChildTemplates(template, true);
    		  }
    		  else {
    			  // An XSL stylesheet contains one or more xsl:message
    			  // instructions.
    			  int rootNodeHandleOfRtf = this.transformToRTF(template);
    			  NodeList nodeList = (new XRTreeFrag(rootNodeHandleOfRtf, m_xcontext, template)).convertToNodeset();    	  
    			  m_xsl_transform_result_with_message = new XNodeSetForDOM(nodeList, m_xcontext);
    		  }
    	  }

    	  if (m_debug)
    		  getTraceManager().emitTraceEndEvent(template);
      }
    }
    catch (org.xml.sax.SAXException se)
    {
    	throw new TransformerException(se);
    }
    finally
    {
      if (!isDefaultTextRule)
        m_xcontext.getVarStack().unlink();
      m_xcontext.popCurrentNode();
      if (!isApplyImports) {
          m_xcontext.popContextNodeList();
      }
      popCurrentMatched();
      
      popElemTemplateElement();
    }
    
    if (m_init_mode_name != null) {
       m_init_mode_name = null;
    }

    return true;
  }
  
  
  /**
   * Execute each of the children of a template element.  This method
   * is only for extension use.
   *
   * @param elem The ElemTemplateElement that contains the children
   * that should execute.
   * NEEDSDOC @param context
   * @param mode The current mode.
   * @param handler The ContentHandler to where the result events
   * should be fed.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  public void executeChildTemplates(
          ElemTemplateElement elem, org.w3c.dom.Node context, QName mode, ContentHandler handler)
            throws TransformerException
  {

    XPathContext xctxt = m_xcontext;

    try
    {
      if ((null != mode) && (m_init_mode_name == null)) {
        pushMode(mode);
      }
      xctxt.pushCurrentNode(xctxt.getDTMHandleFromNode(context));
      executeChildTemplates(elem, handler);
    }
    finally
    {
      xctxt.popCurrentNode();
      
      // I'm not sure where or why this was here.  It is clearly in 
      // error though, without a corresponding pushMode().
      if ((null != mode) && (m_init_mode_name == null)) {
        popMode();
      }
    }
  }

  /**
   * Execute each of the children of a template element.
   *
   * @param elem The ElemTemplateElement that contains the children
   * that should execute.
   * @param shouldAddAttrs true if xsl:attributes should be executed.
   *
   * @throws TransformerException
   * @xsl.usage advanced
   */
  public void executeChildTemplates(
          ElemTemplateElement elem, boolean shouldAddAttrs)
            throws TransformerException
  {

    // Does this element have any children?
    ElemTemplateElement t = elem.getFirstChildElem();

    if (null == t)
      return;      
    
    if (elem.hasTextLitOnly() && m_optimizer)
    { 
      ElemTextLiteral elemTextLiteral = (ElemTextLiteral)t;
      
      char[] chars = elemTextLiteral.getChars();
      
      String strValue = String.valueOf(chars);      
      boolean isExpandText = elemTextLiteral.getExpandTextValue(elemTextLiteral.getParentElem());
      if (isExpandText) {
    	  Vector xslVars = elemTextLiteral.getXslVars();
    	  int xslVarsGlobalSize = elemTextLiteral.getXslVarsGlobalSize();
    	  strValue = t.getStrValueAfterExpandTextProcessing(strValue, this, xslVars, xslVarsGlobalSize);
      }
      
      try
      {
    	  this.pushElemTemplateElement(t);

    	  if (m_serializationHandler instanceof SerializerBase) {
    		  CharacterMapConfig charMapConfig = ((SerializerBase)m_serializationHandler).getCharMapConfig();
    		  if (charMapConfig != null) {
    			  // xsl:character-map transformation        	        	
    			  strValue = XslTransformEvaluationHelper.characterMapTransformation(strValue, charMapConfig);
    			  chars = strValue.toCharArray();
    		  }
    	  }

    	  m_serializationHandler.characters(chars, 0, chars.length);
      }
      catch(SAXException se)
      {
    	  throw new TransformerException(se);
      }
      finally
      {
    	  this.popElemTemplateElement();
      }
      
      return;
    }
    
    if ((elem instanceof ElemTemplate) && (t instanceof ElemCallTemplate)) {
       ElemTemplate elemTemplate = (ElemTemplate)elem;       
       ElemCallTemplate elemCallTemplate = (ElemCallTemplate)t;
       
       List<QName> list1 = elemTemplate.getTunnelParamNameList();
       List<XObject> list2 = elemTemplate.getTunnelParamValueList();
       
       ElemWithParam[] withParamArr = elemCallTemplate.gerWithParamArr();
       
       if ((withParamArr == null) && (list1.size() > 0)) {
    	   elemCallTemplate.setTunnelParamNameList(list1);
    	   elemCallTemplate.setTunnelParamValueList(list2);    	  
       }
    }

    XPathContext xctxt = m_xcontext;
    xctxt.pushSAXLocatorNull();
    int currentTemplateElementsTop = m_currentTemplateElements.size();
    m_currentTemplateElements.push(null);

    try
    {
    	// Loop through the children of the template, calling execute on 
    	// each of them.

    	boolean xslWithParamCount = false;
    	if (m_xslWithParamList.size() > 0) {
    		xslWithParamCount = true; 
    	}

    	int xslParamOffset = -1;
    	VariableStack varStack = xctxt.getVarStack();
    	int currStackFrame = varStack.getStackFrame();
    	int currentNode = xctxt.getCurrentNode();
    	SourceLocator srcLocator = xctxt.getSAXLocator();
    	for (; t != null; t = t.getNextSiblingElem())
    	{    		
    		if (t.getParentElem() != null) {
    		   expandTextErrorHandling(t);
    	    }
    		
    		xslParamOffset++;
    		if (!shouldAddAttrs
    				&& t.getXSLToken() == Constants.ELEMNAME_ATTRIBUTE)
    			continue;

    		xctxt.setSAXLocator(t);
    		m_currentTemplateElements.setElementAt(t,currentTemplateElementsTop);

    		if ((t instanceof ElemParam) && xslWithParamCount) {
    			ElemWithParam elemWithParam = m_xslWithParamList.get(xslParamOffset);        	        	        	
    			XPath xpath = elemWithParam.getSelect();        	
    			XObject withParamValue = xpath.execute(xctxt, currentNode, xctxt.getNamespaceContext());
    			String sequenceTypeXPathExprStr = elemWithParam.getAs();    			 
    			XPath seqTypeXPath = new XPath(sequenceTypeXPathExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null, true);
  			    XObject seqTypeExpressionEvalResult = seqTypeXPath.execute(xctxt, xctxt.getContextNode(), xctxt.getNamespaceContext());
  			    XPathSequenceType seqExpectedTypeData = (XPathSequenceType)seqTypeExpressionEvalResult;
    			XObject convertedObjValue = XPathSequenceTypeSupport.castXdmValueToAnotherType(withParamValue, sequenceTypeXPathExprStr, seqExpectedTypeData, xctxt);
    			if (convertedObjValue == null) {
    			   throw new TransformerException("An XSL template parameter argument " + (elemWithParam.getName()).toString() + " "
    			   		                                                                + "is not valid with the specified sequence type " 
    					                                                                + sequenceTypeXPathExprStr + ".", elemWithParam);
    			}
    			
    			varStack.setLocalVariable(xslParamOffset, withParamValue, currStackFrame);
    		}
    		else {           
    			t.execute(this);
    		}
    	}
    }
    catch (TransformerException ex) {
    	throw ex;
    }
    catch(RuntimeException re)
    {
    	TransformerException te = new TransformerException(re);
    	te.setLocator(t);
    	throw te;
    }
    finally
    {
      m_currentTemplateElements.pop();
      xctxt.popSAXLocator();
    }

  }
  
  /**
   * Method that supports, to get xsl:function's evaluation result.
   */
  public Object executeChildTemplatesXslFunction(ElemTemplateElement elem, 
		                                         boolean shouldAddAttrs) throws TransformerException {

	  Object result = null;

	  ElemTemplateElement t = elem.getFirstChildElem();

	  if (null == t)
		  return null;      

	  if (elem.hasTextLitOnly() && m_optimizer) {      
		  char[] chars = ((ElemTextLiteral)t).getChars();
		  try {
			  this.pushElemTemplateElement(t);
			  m_serializationHandler.characters(chars, 0, chars.length);
		  }
		  catch(SAXException se)
		  {
			  throw new TransformerException(se);
		  }
		  finally
		  {
			  this.popElemTemplateElement();
		  }
		  
		  return null;
	  }

	  XPathContext xctxt = m_xcontext;
	  xctxt.pushSAXLocatorNull();
	  int currentTemplateElementsTop = m_currentTemplateElements.size();
	  m_currentTemplateElements.push(null);

	  try
	  {
		  for (; t != null; t = t.getNextSiblingElem())
		  {
			  if (!shouldAddAttrs
					  && t.getXSLToken() == Constants.ELEMNAME_ATTRIBUTE)
				  continue;

			  xctxt.setSAXLocator(t);
			  m_currentTemplateElements.setElementAt(t,currentTemplateElementsTop);
			  t.execute(this);
			  if (XslTransformData.m_xpathInlineFunction != null) {
				  result = XslTransformData.m_xpathInlineFunction;
				  break;
			  }
		  }
	  }
	  catch(RuntimeException re)
	  {
		  TransformerException te = new TransformerException(re);
		  te.setLocator(t);
		  throw te;
	  }
	  finally
	  {
		  m_currentTemplateElements.pop();
		  xctxt.popSAXLocator();
	  }

	  return result;
   }
    /**
      * Execute each of the children of a template element.
      *
      * @param elem The ElemTemplateElement that contains the children
      * that should execute.
      * @param handler The ContentHandler to where the result events
      * should be fed.
      *
      * @throws TransformerException
      * @xsl.usage advanced
      */
     public void executeChildTemplates(
             ElemTemplateElement elem, ContentHandler handler)
               throws TransformerException
     {

       SerializationHandler xoh = this.getSerializationHandler();

       // These may well not be the same!  In this case when calling
       // the Redirect extension, it has already set the ContentHandler
       // in the Transformer.
       SerializationHandler savedHandler = xoh;

       try
       {
         xoh.flushPending();

         // %REVIEW% Make sure current node is being pushed.
         LexicalHandler lex = null;
         if (handler instanceof LexicalHandler) {
            lex = (LexicalHandler) handler;
         }
         m_serializationHandler = new ToXMLSAXHandler(handler, lex, savedHandler.getEncoding());
         m_serializationHandler.setTransformer(this);
         executeChildTemplates(elem, true);
       }
       catch (TransformerException e)
       {
         throw e;
       }
       catch (SAXException se) {
       	 throw new TransformerException(se);
       }
       finally
       {
         m_serializationHandler = savedHandler;
    }
  }

  /**
   * Get the keys for the xsl:sort elements.
   *
   * @param foreachOrPerformSort                Valid non null ElemForEach, or ElemPerformSort object
   * @param sourceNodeContext                   The current node context in the source tree,
   *                                            needed to evaluate the Attribute Value Templates.
   *
   * @return A Vector of NodeSortKeys, or null
   *
   * @throws TransformerException
   * 
   * @xsl.usage advanced
   */
  public Vector processSortKeys(Object foreachOrPerformSort, int sourceNodeContext)
          throws TransformerException
  {

    Vector keys = null;
    XPathContext xctxt = m_xcontext;
    
    int nElems;
    if (foreachOrPerformSort instanceof ElemForEach) {
       nElems = ((ElemForEach)foreachOrPerformSort).getSortElemCount();
    }
    else {
       nElems = ((ElemPerformSort)foreachOrPerformSort).getSortElemCount();
    }

    if (nElems > 0)
      keys = new Vector();

    // Traverse the list of xsl:sort elements
    for (int idx = 0; idx < nElems; idx++)
    {
      ElemSort sort = null;
      
      if (foreachOrPerformSort instanceof ElemForEach) {
    	  sort = ((ElemForEach)foreachOrPerformSort).getSortElem(idx);
      }
      else {
    	  sort = ((ElemPerformSort)foreachOrPerformSort).getSortElem(idx);
      }
      
      if (m_debug)
        getTraceManager().emitTraceEvent(sort);
     
      String langString = null;
      if (foreachOrPerformSort instanceof ElemForEach) {
    	  langString =
    			  (null != sort.getLang())
    			  ? sort.getLang().evaluate(xctxt, sourceNodeContext, (ElemForEach)foreachOrPerformSort) : null;
      }
      else {
    	  langString =
    			  (null != sort.getLang())
    			  ? sort.getLang().evaluate(xctxt, sourceNodeContext, (ElemPerformSort)foreachOrPerformSort) : null; 
      }
      
      String dataTypeString = null;
      if (foreachOrPerformSort instanceof ElemForEach) {
    	  dataTypeString = sort.getDataType().evaluate(xctxt,
    			  sourceNodeContext, (ElemForEach)foreachOrPerformSort);
      }
      else {
    	  dataTypeString = sort.getDataType().evaluate(xctxt,
    			  sourceNodeContext, (ElemPerformSort)foreachOrPerformSort);
      }

      if (dataTypeString.indexOf(":") >= 0)
        System.out.println(
          "TODO: Need to write the hooks for QNAME sort data type");
      else if (!(dataTypeString.equalsIgnoreCase(Constants.ATTRVAL_DATATYPE_TEXT))
               &&!(dataTypeString.equalsIgnoreCase(
                 Constants.ATTRVAL_DATATYPE_NUMBER))) {
    	  if (foreachOrPerformSort instanceof ElemForEach) {    	  
    		  ((ElemForEach)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
    				  new Object[]{ Constants.ATTRNAME_DATATYPE,
    						  dataTypeString });
    	  }
    	  else {
    		  ((ElemPerformSort)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
    				  new Object[]{ Constants.ATTRNAME_DATATYPE,
    						  dataTypeString });
    	  }
      }

      boolean treatAsNumbers =
        ((null != dataTypeString) && dataTypeString.equals(
        Constants.ATTRVAL_DATATYPE_NUMBER)) ? true : false;
      
      String orderString = null;
      if (foreachOrPerformSort instanceof ElemForEach) { 
    	  orderString = sort.getOrder().evaluate(xctxt, sourceNodeContext,
    			  (ElemForEach)foreachOrPerformSort);
      }
      else {
    	  orderString = sort.getOrder().evaluate(xctxt, sourceNodeContext,
    			  (ElemPerformSort)foreachOrPerformSort);
      }

      if (!(orderString.equalsIgnoreCase(Constants.ATTRVAL_ORDER_ASCENDING))
              &&!(orderString.equalsIgnoreCase(
                Constants.ATTRVAL_ORDER_DESCENDING))) {
    	  if (foreachOrPerformSort instanceof ElemForEach) {    	  
    		  ((ElemForEach)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                      new Object[]{ Constants.ATTRNAME_ORDER,
                                    orderString });
    	  }
    	  else {
    		  ((ElemPerformSort)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                      new Object[]{ Constants.ATTRNAME_ORDER,
                                    orderString });
    	  }
      }

      boolean descending =
        ((null != orderString) && orderString.equals(
        Constants.ATTRVAL_ORDER_DESCENDING)) ? true : false;
      AVT caseOrder = sort.getCaseOrder();
      boolean caseOrderUpper;

      if (null != caseOrder)
      {
    	  String caseOrderString = null;
    	  if (foreachOrPerformSort instanceof ElemForEach) {
    		  caseOrderString = caseOrder.evaluate(xctxt, sourceNodeContext,
    				  (ElemForEach)foreachOrPerformSort);
    	  }
    	  else {
    		  caseOrderString = caseOrder.evaluate(xctxt, sourceNodeContext,
    				  (ElemPerformSort)foreachOrPerformSort);  
    	  }

        if (!(caseOrderString.equalsIgnoreCase(Constants.ATTRVAL_CASEORDER_UPPER))
                &&!(caseOrderString.equalsIgnoreCase(
                  Constants.ATTRVAL_CASEORDER_LOWER))) {
        	if (foreachOrPerformSort instanceof ElemForEach) {
        		((ElemForEach)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                        new Object[]{ Constants.ATTRNAME_CASEORDER,
                                      caseOrderString });
        	}
        	else {
        		((ElemPerformSort)foreachOrPerformSort).error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                        new Object[]{ Constants.ATTRNAME_CASEORDER,
                                      caseOrderString });
        	}
        }

        caseOrderUpper =
          ((null != caseOrderString) && caseOrderString.equals(
          Constants.ATTRVAL_CASEORDER_UPPER)) ? true : false;
      }
      else
      {
        caseOrderUpper = false;
      }
      
      XPath xpathSelect = sort.getSelect();
      if ((xpathSelect == null) && (sort.getFirstChildElem() == null)) {
    	 SourceLocator srcLocator = xctxt.getSAXLocator();
    	 
    	 xpathSelect = new XPath(".", srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null); 
      }
      
      String collationUri = null;
      AVT collatonAvt = sort.getCollation();
      
      if (collatonAvt != null) {
         collationUri = collatonAvt.evaluate(xctxt, sourceNodeContext, sort);
      }
      
      NodeSortKey nodeSortKey = null;
      
      if (!treatAsNumbers && (xpathSelect.getExpression() instanceof FuncNumber)) {
 		 treatAsNumbers = true; 
 	  }
      
      if (foreachOrPerformSort instanceof ElemForEach) {
    	  nodeSortKey = new NodeSortKey(this, xpathSelect, treatAsNumbers,
    			                        descending, langString, caseOrderUpper, 
    			                        (ElemForEach)foreachOrPerformSort, collationUri);
      }
      else {    	      	  
    	  nodeSortKey = new NodeSortKey(this, xpathSelect, treatAsNumbers,
    			                        descending, langString, caseOrderUpper, 
    			                        (ElemPerformSort)foreachOrPerformSort, collationUri);
      }
      
      keys.addElement(nodeSortKey);    	  	  
      
      if (m_debug)
        getTraceManager().emitTraceEndEvent(sort);
     }

     return keys;
  }
  
  /**
   * Construct sort keys for xsl:sort element(s) within xsl:for-each-group element. 
   * Sort keys are the sorting criteria, according to which, xsl:for-each-group 
   * groups shall be sorted.
   * 
   * The contents within any of these groups, shall not be sorted. Only the groups
   * themselves shall be reordered within the XSLT transformation result, 
   * after sorting of groups is completed.
   * 
   * Multiple xsl:sort elements within xsl:for-each-group are considered with
   * major to minor order (i.e, from first to next and so on, in the XML 
   * document instance document order).
   * 
   *
   * @param forEachGroup        the current ElemForEachGroup object instance.
   *                          
   * @param sourceNodeContext   the current node context in the source tree.                          
   *
   * @return a Vector of NodeSortKey objects.
   *
   * @throws TransformerException
   * 
   * @xsl.usage advanced
   */
  public Vector processSortKeysForEachGroup(ElemForEachGroup forEachGroup, int sourceNodeContext)
                                                                  throws TransformerException {
        Vector sortKeys = null;
        
        XPathContext xctxt = m_xcontext;
        int nElems = forEachGroup.getSortElemCount();
    
        if (nElems > 0) {
           sortKeys = new Vector();
        }
    
        // create a vector of sort keys. this vector is ordered, as per xsl:sort elements 
        // document order with which this vector is been created. 
        for (int idx = 0; idx < nElems; idx++) {
              ElemSort sortElem = forEachGroup.getSortElem(idx);
              
              if (m_debug) {
                 getTraceManager().emitTraceEvent(sortElem);
              }
             
              String langString = (null != sortElem.getLang())
                                             ? sortElem.getLang().evaluate(xctxt, 
                                                          sourceNodeContext, forEachGroup) : null;
              String dataTypeString = sortElem.getDataType().evaluate(xctxt,
                                                                sourceNodeContext, forEachGroup);
        
              if (dataTypeString.indexOf(":") >= 0) {
                 System.out.println("TODO: Need to handle XML qname sort data type");
              }
              else if (!(dataTypeString.equalsIgnoreCase(Constants.ATTRVAL_DATATYPE_TEXT))
                                && !(dataTypeString.equalsIgnoreCase(Constants.ATTRVAL_DATATYPE_NUMBER))) {
                     forEachGroup.error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                                              new Object[]{ Constants.ATTRNAME_DATATYPE, dataTypeString });
              }
              
              boolean treatAsNumbers = ((null != dataTypeString) && dataTypeString.equals(
                                                      Constants.ATTRVAL_DATATYPE_NUMBER)) ? true : false;
              String orderString = (sortElem.getOrder()).evaluate(xctxt, sourceNodeContext, forEachGroup);
        
              if (!(orderString.equalsIgnoreCase(Constants.ATTRVAL_ORDER_ASCENDING))
                                        && !(orderString.equalsIgnoreCase(Constants.ATTRVAL_ORDER_DESCENDING))) {
                 forEachGroup.error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE,
                                                        new Object[]{ Constants.ATTRNAME_ORDER, orderString });
              }
        
              boolean descending = ((null != orderString) && orderString.equals(
                                                 Constants.ATTRVAL_ORDER_DESCENDING)) ? true : false;
              AVT caseOrder = sortElem.getCaseOrder();
              boolean caseOrderUpper;
        
              if (caseOrder != null) {
                String caseOrderString = caseOrder.evaluate(xctxt, sourceNodeContext, forEachGroup);
        
                if (!(caseOrderString.equalsIgnoreCase(Constants.ATTRVAL_CASEORDER_UPPER))
                                                      && !(caseOrderString.equalsIgnoreCase(
                                                                             Constants.ATTRVAL_CASEORDER_LOWER))) {
                   forEachGroup.error(XSLTErrorResources.ER_ILLEGAL_ATTRIBUTE_VALUE, new Object[]{ 
                                                             Constants.ATTRNAME_CASEORDER, caseOrderString });
                }
        
                caseOrderUpper = ((null != caseOrderString) && caseOrderString.equals(
                                                                  Constants.ATTRVAL_CASEORDER_UPPER)) ? true : false;
              }
              else
              {
                  caseOrderUpper = false;
              }
        
              sortKeys.addElement(new NodeSortKey(this, sortElem.getSelect(), treatAsNumbers,
                                                           descending, langString, caseOrderUpper,
                                                           forEachGroup, null));
              if (m_debug) {
                 getTraceManager().emitTraceEndEvent(sortElem);
              }          
         }
    
         return sortKeys;
     
  }

  //==========================================================
  // SECTION: TransformState implementation
  //==========================================================
  
  /**
   * Get the stack of ElemTemplateElements.
   * 
   * @return A copy of stack that contains the xsl element instructions, 
   * the earliest called in index zero, and the latest called in index size()-1.
   */
  public Vector getElementCallstack()
  {
  	Vector elems = new Vector();
  	int nStackSize = m_currentTemplateElements.size();
  	for (int i = 0; i < nStackSize; i++)
  	{
  		ElemTemplateElement elem = (ElemTemplateElement) m_currentTemplateElements.elementAt(i);
  		if (null != elem)
  		{
  			elems.addElement(elem);
  		}
  	}
  	return elems;
  }
  
  /**
   * Get the count of how many elements are 
   * active.
   * @return The number of active elements on 
   * the currentTemplateElements stack.
   */
  public int getCurrentTemplateElementsCount()
  {
  	return m_currentTemplateElements.size();
  }
  
  
  /**
   * Get the count of how many elements are 
   * active.
   * @return The number of active elements on 
   * the currentTemplateElements stack.
   */
  public ObjectStack getCurrentTemplateElements()
  {
  	return m_currentTemplateElements;
  }

  /**
   * Push the current template element.
   *
   * @param elem The current ElemTemplateElement (may be null, and then
   * set via setCurrentElement).
   */
  public void pushElemTemplateElement(ElemTemplateElement elem)
  {
    m_currentTemplateElements.push(elem);
  }

  /**
   * Pop the current template element.
   */
  public void popElemTemplateElement()
  {
    m_currentTemplateElements.pop();
  }

  /**
   * Set the top of the current template elements
   * stack.
   *
   * @param e The current ElemTemplateElement about to
   * be executed.
   */
  public void setCurrentElement(ElemTemplateElement e)
  {
    m_currentTemplateElements.setTop(e);
  }

  /**
   * Retrieves the current ElemTemplateElement that is
   * being executed.
   *
   * @return The current ElemTemplateElement that is executing,
   * should not normally be null.
   */
  public ElemTemplateElement getCurrentElement()
  {
    return (m_currentTemplateElements.size() > 0) ? 
        (ElemTemplateElement) m_currentTemplateElements.peek() : null;
  }

  /**
   * This method retrieves the current context node
   * in the source tree.
   *
   * @return The current context node (should never be null?).
   */
  public int getCurrentNode()
  {
    return m_xcontext.getCurrentNode();
  }
  
  /**
   * Get the call stack of xsl:template elements.
   * 
   * @return A copy of stack that contains the xsl:template 
   * (ElemTemplate) instructions, the earliest called in index 
   * zero, and the latest called in index size()-1.
   */
  public Vector getTemplateCallstack()
  {
  	Vector elems = new Vector();
  	int nStackSize = m_currentTemplateElements.size();
  	for (int i = 0; i < nStackSize; i++)
  	{
  		ElemTemplateElement elem = (ElemTemplateElement) m_currentTemplateElements.elementAt(i);
  		if (null != elem && (elem.getXSLToken() != Constants.ELEMNAME_TEMPLATE))
  		{
  			elems.addElement(elem);
  		}
  	}
  	return elems;
  }


  /**
   * This method retrieves the xsl:template
   * that is in effect, which may be a matched template
   * or a named template.
   *
   * <p>Please note that the ElemTemplate returned may
   * be a default template, and thus may not have a template
   * defined in the stylesheet.</p>
   *
   * @return The current xsl:template, should not be null.
   */
  public ElemTemplate getCurrentTemplate()
  {

    ElemTemplateElement elem = getCurrentElement();

    while ((null != elem)
           && (elem.getXSLToken() != Constants.ELEMNAME_TEMPLATE))
    {
      elem = elem.getParentElem();
    }

    return (ElemTemplate) elem;
  }

  /**
   * Push both the current xsl:template or xsl:for-each onto the
   * stack, along with the child node that was matched.
   * (Note: should this only be used for xsl:templates?? -sb)
   *
   * @param template xsl:template or xsl:for-each.
   * @param child The child that was matched.
   */
  public void pushPairCurrentMatched(ElemTemplateElement template, int child)
  {
    m_currentMatchTemplates.push(template);
    m_currentMatchedNodes.push(child);
  }

  /**
   * Pop the elements that were pushed via pushPairCurrentMatched.
   */
  public void popCurrentMatched()
  {
    m_currentMatchTemplates.pop();
    m_currentMatchedNodes.pop();
  }

  /**
   * This method retrieves the xsl:template
   * that was matched.  Note that this may not be
   * the same thing as the current template (which
   * may be from getCurrentElement()), since a named
   * template may be in effect.
   *
   * @return The pushed template that was pushed via pushPairCurrentMatched.
   */
  public ElemTemplate getMatchedTemplate()
  {
    return (ElemTemplate) m_currentMatchTemplates.peek();
  }

  /**
   * Retrieves the node in the source tree that matched
   * the template obtained via getMatchedTemplate().
   *
   * @return The matched node that corresponds to the
   * match attribute of the current xsl:template.
   */
  public int getMatchedNode()
  {
    return m_currentMatchedNodes.peepTail();
  }

  /**
   * Get the current context node list.
   *
   * @return A reset clone of the context node list.
   */
  public DTMCursorIterator getContextNodeList()
  {

    try
    {
      DTMCursorIterator cnl = m_xcontext.getContextNodeList();

      return (cnl == null) ? null : (DTMCursorIterator) cnl.cloneWithReset();
    }
    catch (CloneNotSupportedException cnse)
    {

      // should never happen.
      return null;
    }
  }

  /**
   * Get the TrAX Transformer object in effect.
   *
   * @return This object.
   */
  public Transformer getTransformer()
  {
    return this;
  }

  //==========================================================
  // SECTION: Accessor Functions
  //==========================================================

  /**
   * Set the stylesheet for this processor.  If this is set, then the
   * process calls that take only the input .xml will use
   * this instead of looking for a stylesheet PI.  Also,
   * setting the stylesheet is needed if you are going
   * to use the processor as a SAX ContentHandler.
   *
   * @param stylesheetRoot A non-null StylesheetRoot object,
   * or null if you wish to clear the stylesheet reference.
   */
  public void setStylesheet(StylesheetRoot stylesheetRoot)
  {
    m_stylesheetRoot = stylesheetRoot;
  }

  /**
   * Get the current stylesheet for this processor.
   *
   * @return The stylesheet that is associated with this
   * transformer.
   */
  public final StylesheetRoot getStylesheet()
  {
    return m_stylesheetRoot;
  }

  /**
   * Get quietConflictWarnings property. If the quietConflictWarnings
   * property is set to true, warnings about pattern conflicts won't be
   * printed to the diagnostics stream.
   *
   * @return True if this transformer should not report
   * template match conflicts.
   */
  public boolean getQuietConflictWarnings()
  {
    return m_quietConflictWarnings;
  }

  /**
   * If the quietConflictWarnings property is set to
   * true, warnings about pattern conflicts won't be
   * printed to the diagnostics stream.
   * False by default.
   * (Currently setting this property will have no effect.)
   *
   * @param b true if conflict warnings should be suppressed.
   */
  public void setQuietConflictWarnings(boolean b)
  {
    m_quietConflictWarnings = b;
  }

  /**
   * Set the execution context for XPath.
   *
   * @param xcontext A non-null reference to the XPathContext
   * associated with this transformer.
   * @xsl.usage internal
   */
  public void setXPathContext(XPathContext xcontext)
  {
    m_xcontext = xcontext;
  }

  /**
   * Get the XPath context associated with this transformer.
   *
   * @return The XPathContext reference, never null.
   */
  public final XPathContext getXPathContext()
  {
    return m_xcontext;
  }

  /**
   * Get the object used to guard the stack from
   * recursion.
   *
   * @return The StackGuard object, which should never be null.
   * @xsl.usage internal
   */
  public StackGuard getStackGuard()
  {
    return m_stackGuard;
  }

  /**
   * Get the recursion limit.
   * Used for infinite loop check. If the value is -1, do not
   * check for infinite loops. Anyone who wants to enable that
   * check should change the value of this variable to be the
   * level of recursion that they want to check. Be careful setting
   * this variable, if the number is too low, it may report an
   * infinite loop situation, when there is none.
   * Post version 1.0.0, we'll make this a runtime feature.
   *
   * @return The limit on recursion, or -1 if no check is to be made.
   */
  public int getRecursionLimit()
  {
    return m_stackGuard.getRecursionLimit();
  }

  /**
   * Set the recursion limit.
   * Used for infinite loop check. If the value is -1, do not
   * check for infinite loops. Anyone who wants to enable that
   * check should change the value of this variable to be the
   * level of recursion that they want to check. Be careful setting
   * this variable, if the number is too low, it may report an
   * infinite loop situation, when there is none.
   * Post version 1.0.0, we'll make this a runtime feature.
   *
   * @param limit A number that represents the limit of recursion,
   * or -1 if no checking is to be done.
   */
  public void setRecursionLimit(int limit)
  {
    m_stackGuard.setRecursionLimit(limit);
  }

  /**
   * Get the SerializationHandler object.
   *
   * @return The current SerializationHandler, which may not
   * be the main result tree manager.
   */
  public SerializationHandler getResultTreeHandler() throws javax.xml.transform.TransformerException
  {		
	  if (m_stylesheetRoot.getUseCharacterMaps()) {
	     setCharacterMapConfigOnSerializationHandler();
	  }
	  
	  return m_serializationHandler;
  }

  /**
   * Get the SerializationHandler object.
   *
   * @return The current SerializationHandler, which may not
   * be the main result tree manager.
   */
  public SerializationHandler getSerializationHandler() throws javax.xml.transform.TransformerException
  {	  
	  if (m_stylesheetRoot.getUseCharacterMaps()) {
	     setCharacterMapConfigOnSerializationHandler();
	  }

	  return m_serializationHandler;
  }
  
  /**
   * Get the KeyManager object.
   *
   * @return A reference to the KeyManager object, which should
   * never be null.
   */
  public KeyManager getKeyManager()
  {
    return m_keyManager;
  }

  /**
   * Check to see if this is a recursive attribute definition.
   *
   * @param attrSet A non-null ElemAttributeSet reference.
   *
   * @return true if the attribute set is recursive.
   */
  public boolean isRecursiveAttrSet(ElemAttributeSet attrSet)
  {

    if (null == m_attrSetStack)
    {
      m_attrSetStack = new Stack();
    }

    if (!m_attrSetStack.empty())
    {
      int loc = m_attrSetStack.search(attrSet);

      if (loc > -1)
      {
        return true;
      }
    }

    return false;
  }

  /**
   * Push an executing attribute set, so we can check for
   * recursive attribute definitions.
   *
   * @param attrSet A non-null ElemAttributeSet reference.
   */
  public void pushElemAttributeSet(ElemAttributeSet attrSet)
  {
    m_attrSetStack.push(attrSet);
  }

  /**
   * Pop the current executing attribute set.
   */
  public void popElemAttributeSet()
  {
    m_attrSetStack.pop();
  }

  /**
   * Get the table of counters, for optimized xsl:number support.
   *
   * @return The CountersTable, never null.
   */
  public CountersTable getCountersTable()
  {

    if (null == m_countersTable)
      m_countersTable = new CountersTable();

    return m_countersTable;
  }

  /**
   * Tell if the current template rule is null, i.e. if we are
   * directly within an apply-templates.  Used for xsl:apply-imports.
   *
   * @return True if the current template rule is null.
   */
  public boolean currentTemplateRuleIsNull()
  {
    return ((!m_currentTemplateRuleIsNull.isEmpty())
            && (m_currentTemplateRuleIsNull.peek() == true));
  }

  /**
   * Push true if the current template rule is null, false
   * otherwise.
   *
   * @param b True if the we are executing an xsl:for-each
   * (or xsl:call-template?).
   */
  public void pushCurrentTemplateRuleIsNull(boolean b)
  {
    m_currentTemplateRuleIsNull.push(b);
  }

  /**
   * Push true if the current template rule is null, false
   * otherwise.
   */
  public void popCurrentTemplateRuleIsNull()
  {
    m_currentTemplateRuleIsNull.pop();
  }

  /**
   * Push a funcion result for the currently active EXSLT
   * <code>func:function</code>.
   * 
   * @param val the result of executing an EXSLT
   * <code>func:result</code> instruction for the current
   * <code>func:function</code>.
   */
  public void pushCurrentFuncResult(Object val) {
    m_currentFuncResult.push(val);
  }

  /**
   * Pops the result of the currently active EXSLT <code>func:function</code>.
   * 
   * @return the value of the <code>func:function</code>
   */
  public Object popCurrentFuncResult() {
    return m_currentFuncResult.pop();
  }

  /**
   * Determines whether an EXSLT <code>func:result</code> instruction has been
   * executed for the currently active EXSLT <code>func:function</code>.
   * 
   * @return <code>true</code> if and only if a <code>func:result</code>
   * instruction has been executed
   */
  public boolean currentFuncResultSeen() {
    return !m_currentFuncResult.empty()
               && m_currentFuncResult.peek() != null;
  }

  /**
   * Return the message manager.
   *
   * @return The message manager, never null.
   */
  public MsgMgr getMsgMgr()
  {

    if (null == m_msgMgr)
      m_msgMgr = new MsgMgr(this);

    return m_msgMgr;
  }

  /**
   * Set the error event listener.
   *
   * @param listener The new error listener.
   * @throws IllegalArgumentException if
   */
  public void setErrorListener(ErrorListener listener)
          throws IllegalArgumentException
  {

    synchronized (m_reentryGuard)
    {
    	if (listener == null)
    		throw new IllegalArgumentException(XSLMessages.createMessage(XSLTErrorResources.ER_NULL_ERROR_HANDLER, null)); //"Null error handler");

    	m_errorHandler = listener;
    }
  }

  /**
   * Get the current error event handler.
   *
   * @return The current error handler, which should never be null.
   */
  public ErrorListener getErrorListener()
  {
    return m_errorHandler;
  }

  /**
   * Get an instance of the trace manager for this transformation.
   * This object can be used to set trace listeners on various
   * events during the transformation.
   *
   * @return A reference to the TraceManager, never null.
   */
  public TraceManager getTraceManager()
  {
    return m_traceManager;
  }

  /**
   * Look up the value of a feature.
   *
   * <p>The feature name is any fully-qualified URI.  It is
   * possible for an TransformerFactory to recognize a feature name but
   * to be unable to return its value; this is especially true
   * in the case of an adapter for a SAX1 Parser, which has
   * no way of knowing whether the underlying parser is
   * validating, for example.</p>
   *
   * <h3>Open issues:</h3>
   * <dl>
   *    <dt><h4>Should getFeature be changed to hasFeature?</h4></dt>
   *    <dd>Keith Visco writes: Should getFeature be changed to hasFeature?
   *        It returns a boolean which indicated whether the "state"
   *        of feature is "true or false". I assume this means whether
   *        or not a feature is supported? I know SAX is using "getFeature",
   *        but to me "hasFeature" is cleaner.</dd>
   * </dl>
   *
   * @param name The feature name, which is a fully-qualified
   *        URI.
   * @return The current state of the feature (true or false).
   * @throws org.xml.sax.SAXNotRecognizedException When the
   *            TransformerFactory does not recognize the feature name.
   * @throws org.xml.sax.SAXNotSupportedException When the
   *            TransformerFactory recognizes the feature name but
   *            cannot determine its value at this time.
   *
   * @throws SAXNotRecognizedException
   * @throws SAXNotSupportedException
   */
  public boolean getFeature(String name)
          throws SAXNotRecognizedException, SAXNotSupportedException
  {

    if ("http://xml.org/trax/features/sax/input".equals(name))
      return true;
    else if ("http://xml.org/trax/features/dom/input".equals(name))
      return true;

    throw new SAXNotRecognizedException(name);
  }
  
  /**
   * Get an XSL transformation's present mode value.
   *  
   * @return						QName object reference of the mode 
   */
  public QName getMode()
  {
	  QName result = null;
	  
	  if (m_init_mode_name != null) {
		 result = new QName(m_init_mode_name); 
	  }
	  else {
		 result = m_modes.isEmpty() ? null : (QName) m_modes.peek();
	  }
	  
	  return result;
  }
  
  /**
   * Push an XSL mode reference, to mode stack.
   * 
   * @param mode					QName object value of the mode
   */
  public void pushMode(QName mode)
  {
    m_modes.push(mode);
  }

  /**
   * Pop an XSL mode reference, from mode stack.
   */
  public void popMode()
  {
	if (!m_modes.empty()) {
       m_modes.pop();
	}
  }
  
  /**
   * Method definition, to get XSL transformation's current mode 
   * reference, for the given XSL evaluation context.
   * 
   * @return				QName object reference of the mode
   */
  public QName getCurrentMode() {
	  
	  QName result = null;
	  
	  if (!m_modes.isEmpty()) {
		 Object stackTop = m_modes.pop();
		 if ((stackTop != null) && !m_modes.isEmpty()) {
			result = (QName)m_modes.peek();
			
			m_modes.push(stackTop);
		 }
	  }
	  
	  return result;
  }

  /**
   * Called by SourceTreeHandler to start the transformation
   *  in a separate thread
   *
   * NEEDSDOC @param priority
   */
  public void runTransformThread(int priority)
  {

    // used in SourceTreeHandler
    Thread t = ThreadControllerWrapper.runThread(this, priority);
    this.setTransformThread(t);
  }

  /**
   * Called by this.transform() if isParserEventsOnMain()==false.
   *  Similar with runTransformThread(), but no priority is set
   *  and setTransformThread is not set.
   */
  public void runTransformThread()
  {
    ThreadControllerWrapper.runThread(this, -1);
  }
  
  /**
   * Called by CoRoutineSAXParser. Launches the CoroutineSAXParser
   * in a thread, and prepares it to invoke the parser from that thread
   * upon request. 
   *  
   */
  public static void runTransformThread(Runnable runnable)
  {
    ThreadControllerWrapper.runThread(runnable, -1);
  }

  /**
   * Used by SourceTreeHandler to wait until the transform
   *   completes
   *
   * @throws SAXException
   */
  public void waitTransformThread() throws SAXException
  {

    // This is called to make sure the task is done.
    // It is possible that the thread has been reused -
    // but for a different transformation. ( what if we 
    // recycle the transformer ? Not a problem since this is
    // still in use. )
    Thread transformThread = this.getTransformThread();

    if (null != transformThread)
    {
      try
      {
        ThreadControllerWrapper.waitThread(transformThread, this);

        if (!this.hasTransformThreadErrorCatcher())
        {
          Exception e = this.getExceptionThrown();

          if (null != e)
          {
            e.printStackTrace();
            throw new org.xml.sax.SAXException(e);
          }
        }

        this.setTransformThread(null);
      }
      catch (InterruptedException ie){}
    }
  }

  /**
   * Get the exception thrown by the secondary thread (normally
   * the transform thread).
   *
   * @return The thrown exception, or null if no exception was
   * thrown.
   */
  public Exception getExceptionThrown()
  {
    return m_exceptionThrown;
  }

  /**
   * Set the exception thrown by the secondary thread (normally
   * the transform thread).
   *
   * @param e The thrown exception, or null if no exception was
   * thrown.
   */
  public void setExceptionThrown(Exception e)
  {
    m_exceptionThrown = e;
  }

  /**
   * This is just a way to set the document for run().
   *
   * @param doc A non-null reference to the root of the
   * tree to be transformed.
   */
  public void setSourceTreeDocForThread(int doc)
  {
    m_doc = doc;
  }

  /**
   * Set the input source for the source tree, which is needed if the
   * parse thread is not the main thread, in order for the parse
   * thread's run method to get to the input source.
   *
   * @param source The input source for the source tree.
   */
  public void setXMLSource(Source source)
  {
    m_xmlSource = source;
  }

  /**
   * Tell if the transform method is completed.
   *
   * @return True if transformNode has completed, or
   * an exception was thrown.
   */
  public boolean isTransformDone()
  {

    synchronized (this)
    {
      return m_isTransformDone;
    }
  }

  /**
   * Set if the transform method is completed.
   *
   * @param done True if transformNode has completed, or
   * an exception was thrown.
   */
  public void setIsTransformDone(boolean done)
  {

    synchronized (this)
    {
      m_isTransformDone = done;
    }
  }

  /**
   * From a secondary thread, post the exception, so that
   * it can be picked up from the main thread.
   *
   * @param e The exception that was thrown.
   */
  void postExceptionFromThread(Exception e)
  {

    // Commented out in response to problem reported by Nicola Brown <Nicola.Brown@jacobsrimell.com>
    //    if (m_reportInPostExceptionFromThread)
    //    {
    //      // Consider re-throwing the exception if this flag is set.
    //      e.printStackTrace();
    //    }
    // %REVIEW Need DTM equivelent?    
    //    if (m_inputContentHandler instanceof SourceTreeHandler)
    //    {
    //      SourceTreeHandler sth = (SourceTreeHandler) m_inputContentHandler;
    //
    //      sth.setExceptionThrown(e);
    //    }
 //   ContentHandler ch = getContentHandler();

    //    if (ch instanceof SourceTreeHandler)
    //    {
    //      SourceTreeHandler sth = (SourceTreeHandler) ch;
    //      ((TransformerImpl)(sth.getTransformer())).postExceptionFromThread(e);
    //    }
    m_isTransformDone = true;
    m_exceptionThrown = e;
    ;  // should have already been reported via the error handler?

    synchronized (this)
    {

      // See message from me on 3/27/2001 to Patrick Moore.
      //      String msg = e.getMessage();
      // System.out.println(e.getMessage());
      // Is this really needed?  -sb
      notifyAll();

      //      if (null == msg)
      //      {
      //
      //        // m_throwNewError = false;
      //        e.printStackTrace();
      //      }
      // throw new org.apache.xml.utils.WrappedRuntimeException(e);
    }
  }

  /**
   * Run the transform thread.
   */
  public void run()
  {

    m_hasBeenReset = false;

    try
    {

      // int n = ((SourceTreeHandler)getInputContentHandler()).getDTMRoot();
      // transformNode(n);
      try
      {
        m_isTransformDone = false;
        
        // Should no longer be needed...
//          if (m_inputContentHandler instanceof TransformerHandlerImpl)
//          {
//            TransformerHandlerImpl thi = (TransformerHandlerImpl)m_inputContentHandler;
//            thi.waitForInitialEvents();
//          }

        transformNode(m_doc);
        
      }
      catch (Exception e)
      {
        // e.printStackTrace();

        // Strange that the other catch won't catch this...
        if (null != m_transformThread)
          postExceptionFromThread(e);   // Assume we're on the main thread
        else 
          throw new RuntimeException(e.getMessage());
      }
      finally
      {
        m_isTransformDone = true;

        if (m_inputContentHandler instanceof TransformerHandlerImpl)
        {
          ((TransformerHandlerImpl) m_inputContentHandler).clearCoRoutine();
        }

        //        synchronized (this)
        //        {
        //          notifyAll();
        //        }
      }
    }
    catch (Exception e)
    {

      // e.printStackTrace();
      if (null != m_transformThread)
        postExceptionFromThread(e);
      else 
        throw new RuntimeException(e.getMessage());         // Assume we're on the main thread.
    }
  }

  // Fragment re-execution interfaces for a tool.

  /**
   * This will get a snapshot of the current executing context 
   *
   *
   * @return TransformSnapshot object, snapshot of executing context
   * @deprecated This is an internal tooling API that nobody seems to be using
   */
  public TransformSnapshot getSnapshot()
  {
    return new TransformSnapshotImpl(this);
  }

  /**
   * This will evaluate the following XSLT instructions
   * from the snapshot point, after the stylesheet execution
   * context has been reset from the snapshot point. 
   *
   * @param ts The snapshot of where to start execution
   *
   * @throws TransformerException
   * @deprecated This is an internal tooling API that nobody seems to be using
   */
  public void executeFromSnapshot(TransformSnapshot ts)
          throws TransformerException
  {

    ElemTemplateElement template = getMatchedTemplate();
    int child = getMatchedNode();

    pushElemTemplateElement(template);  //needed??
    m_xcontext.pushCurrentNode(child);  //needed??
    this.executeChildTemplates(template, true);  // getResultTreeHandler());
  }

  /**
   * This will reset the stylesheet execution context
   * from the snapshot point.
   *
   * @param ts The snapshot of where to start execution
   * @deprecated This is an internal tooling API that nobody seems to be using
   */
  public void resetToStylesheet(TransformSnapshot ts)
  {
    ((TransformSnapshotImpl) ts).apply(this);
  }

  /**
   * NEEDSDOC Method stopTransformation 
   *
   */
  public void stopTransformation(){}

  /**
   * Test whether whitespace-only text nodes are visible in the logical
   * view of <code>DTM</code>. Normally, this function
   * will be called by the implementation of <code>DTM</code>;
   * it is not normally called directly from
   * user code.
   *
   * @param elementHandle int Handle of the element.
   * @return one of NOTSTRIP, STRIP, or INHERIT.
   */
  public short getShouldStripSpace(int elementHandle, DTM dtm)
  {

    try
    {
      org.apache.xalan.templates.WhiteSpaceInfo info =
        m_stylesheetRoot.getWhiteSpaceInfo(m_xcontext, elementHandle, dtm);

      if (null == info)
      {
        return DTMWSFilter.INHERIT;
      }
      else
      {

        // System.out.println("getShouldStripSpace: "+info.getShouldStripSpace());
        return info.getShouldStripSpace()
               ? DTMWSFilter.STRIP : DTMWSFilter.NOTSTRIP;
      }
    }
    catch (TransformerException se)
    {
      return DTMWSFilter.INHERIT;
    }
  }
  /**
   * Initializer method.
   *
   * @param transformer non-null transformer instance
   * @param realHandler Content Handler instance
   */
   public void init(ToXMLSAXHandler h,Transformer transformer, ContentHandler realHandler)
   {
      h.setTransformer(transformer);
      h.setContentHandler(realHandler);
   }
      
   public void setSerializationHandler(SerializationHandler xoh)
   {
      m_serializationHandler = xoh;
   }
   
   
     
	/**
	 * Emit characters, cdate events.
	 * @see org.apache.xml.serializer.SerializerTrace#emitGenerateEvent(int, char[], int, int)
	 */
	public void emitGenerateEvent(
		int eventType,
		char[] ch,
		int start,
		int length) {
			
		GenerateEvent ge = new GenerateEvent(this, eventType, ch, start, length);
		m_traceManager.emitGenerateEvent(ge);					
	}

	/**
	 * Emit startElement, endElement events.
	 * @see org.apache.xml.serializer.SerializerTrace#emitGenerateEvent(int, String, Attributes)
	 */
	public void emitGenerateEvent(
		int eventType,
		String name,
		Attributes atts) {
			
		GenerateEvent ge = new GenerateEvent(this, eventType, name, atts);
		m_traceManager.emitGenerateEvent(ge);					
	}

	/**
	 * Emit processingInstruction events.
	 * @see org.apache.xml.serializer.SerializerTrace#emitGenerateEvent(int, String, String)
	 */
	public void emitGenerateEvent(int eventType, String name, String data) {
		GenerateEvent ge = new GenerateEvent(this, eventType, name,data);
		m_traceManager.emitGenerateEvent(ge);				
	}

	/**
	 * Emit comment and entity ref events.
	 * @see org.apache.xml.serializer.SerializerTrace#emitGenerateEvent(int, String)
	 */
	public void emitGenerateEvent(int eventType, String data) {
		GenerateEvent ge = new GenerateEvent(this, eventType, data);
		m_traceManager.emitGenerateEvent(ge);		
	}

	/**
	 * Emit startDocument, endDocument events.
	 * @see org.apache.xml.serializer.SerializerTrace#emitGenerateEvent(int)
	 */
	public void emitGenerateEvent(int eventType) {
		GenerateEvent ge = new GenerateEvent(this, eventType);
		m_traceManager.emitGenerateEvent(ge);
	}

    /**
     * @see org.apache.xml.serializer.SerializerTrace#hasTraceListeners()
     */
    public boolean hasTraceListeners() {
        return m_traceManager.hasTraceListeners();
    }

    public boolean getDebug() {
        return m_debug;
    }

    public void setDebug(boolean b) {
        m_debug = b;
    }

    /**
     * @return Incremental flag
     */
    public boolean getIncremental() {
        return m_incremental;
    }

    /**
     * @return Optimization flag
     */
    public boolean getOptimize() {
        return m_optimizer;
    }

    /**
     * @return Source location flag
     */
    public boolean getSource_location() {
        return m_source_location;
    }

    public boolean isXslIterateBreakEvaluated() {
        return m_isXslIterateBreakEvaluated;
    }

    public void setXslIterateBreakEvaluated(boolean isXslIterateBreakEvaluated) {
        this.m_isXslIterateBreakEvaluated = isXslIterateBreakEvaluated;
    }

    public boolean isXslIterateOnCompletionActive() {
        return m_isXslIterateOnCompletionActive;
    }

    public void setXslIterateOnCompletionActive(boolean isXslIterateOnCompletionActive) {
        this.m_isXslIterateOnCompletionActive = isXslIterateOnCompletionActive;
    }

	public Source getSource() {
		return m_source;
	}

	public void setSource(Source source) {
		this.m_source = source;
	}
	
	public String getUriStrOfXslStylesheet() {
		return m_uriStrOfXslStylesheet;
	}

	public void setUriStrOfXslStylesheet(String uriStrOfXslStylesheet) {
		this.m_uriStrOfXslStylesheet = uriStrOfXslStylesheet;
	}

	public void setXslNextMatchWithParamList(List<ElemWithParam> xslWithParamList) {		
		m_xslWithParamList = xslWithParamList; 		
	}
	
	/**
	 * Method definition, to populate CharacterMapConfig run-time 
	 * object from all eligible XSL xsl:output-character elements,
	 * and set this information within an XSL run-time SerializationHandler 
	 * object instance. 
	 */
	private void setCharacterMapConfigOnSerializationHandler() throws javax.xml.transform.TransformerException {
		
		// There can be more than one xsl:output elements within an 
		// XSL stylesheet. We need to accumulate xsl:character-map names
		// from all of them.
		NodeList stylesheetRootChildNodes = m_stylesheetRoot.getChildNodes();
		int childNodeLen = stylesheetRootChildNodes.getLength();
		List<String> charMapNameList = new ArrayList<String>();
		for (int idx = 0; idx < childNodeLen; idx++) {
			Node node = stylesheetRootChildNodes.item(idx);
			if (node instanceof OutputProperties) {
				OutputProperties outputProperties2 = (OutputProperties)node;
				String useCharacterMapsStr2 = outputProperties2.getProperty(Constants.ATTRNAME_USE_CHARACTER_MAPS);
				if (useCharacterMapsStr2 != null) {
					String[] charMapNameArr = useCharacterMapsStr2.split("\\s+");
					List<String> strList = Arrays.asList(charMapNameArr);
					charMapNameList.addAll(strList);
				}
			}
		}

		if (charMapNameList.size() > 0) {
			CharacterMapConfig charMapConfig = new CharacterMapConfig();				
			String[] charMapNameArr = charMapNameList.toArray(new String[0]);
			
			// Check that all the xsl:character-map names within an array 
			// charMapNameArr have an XSL xsl:character-map definition 
			// within the stylesheet.
			for (int idx = 0; idx < charMapNameArr.length; idx++) {
				String charMapNameStr = charMapNameArr[idx];
				stylesheetRootChildNodes = m_stylesheetRoot.getChildNodes();
				boolean xslCharacterMapDefnAbsent = true;
				for (int idx2 = 0; idx2 < stylesheetRootChildNodes.getLength(); idx2++) {
					Node node = stylesheetRootChildNodes.item(idx2);
					if (node instanceof ElemCharacterMap) {
						ElemCharacterMap elemCharacterMap = (ElemCharacterMap)node;
						String charMapNameStr2 = (elemCharacterMap.getName()).toNamespacedString();
						if (charMapNameStr2.equals(charMapNameStr)) {
							xslCharacterMapDefnAbsent = false;
							
							break;
						}
					}
				}
				
				if (xslCharacterMapDefnAbsent) {
					throw new javax.xml.transform.TransformerException("XTSE1590 : An XSL 'character-map' instruction with name '" + 
				                                                                                  charMapNameStr + "' has not been declared within the stylesheet.");					
				}
			}
			
			for (int idx = 0; idx < charMapNameArr.length; idx++) {
				String charMapNameStr = charMapNameArr[idx];
				stylesheetRootChildNodes = m_stylesheetRoot.getChildNodes();
				childNodeLen = stylesheetRootChildNodes.getLength();	  	  
				for (int idx2 = 0; idx2 < childNodeLen; idx2++) {
					Node node = stylesheetRootChildNodes.item(idx2);
					if (node instanceof ElemCharacterMap) {
						ElemCharacterMap elemCharacterMap = (ElemCharacterMap)node;
						String charMapNameStr2 = (elemCharacterMap.getName()).toNamespacedString();														
						if (charMapNameStr2.equals(charMapNameStr)) {
							Vector useCharacterMaps = elemCharacterMap.getUseCharacterMaps();
							if (useCharacterMaps != null) {
								// xsl:character-map element has 'use-character-map' attribute.
								// Expand 'use-character-map' attribute values, to populate
								// CharacterMapConfig object.
								for (int idx3 = 0; idx3 < useCharacterMaps.size(); idx3++) {
									String charMapName1 = ((QName)(useCharacterMaps.elementAt(idx3))).toNamespacedString();
									for (int idx4 = 0; idx4 < childNodeLen; idx4++) {
										Node node2 = stylesheetRootChildNodes.item(idx4);
										if (node2 instanceof ElemCharacterMap) {
											ElemCharacterMap elemCharacterMap2 = (ElemCharacterMap)node2;
											String charMapNameStr3 = (elemCharacterMap2.getName()).toNamespacedString();
											if (charMapNameStr3.equals(charMapName1)) {
												ElemTemplateElement elemTemplateElem = elemCharacterMap2.getFirstChildElem();
												while ((elemTemplateElem != null) && (elemTemplateElem instanceof ElemOutputCharacter)) {								
													ElemOutputCharacter elemOutputCharacter = (ElemOutputCharacter)elemTemplateElem;
													Integer chrCodePoint = elemOutputCharacter.getCharacter();
													String str = elemOutputCharacter.getString();
													if (chrCodePoint != null) {
													   charMapConfig.put(chrCodePoint, str);
													}
													elemTemplateElem = elemTemplateElem.getNextSiblingElem();
												}
											}
										}
									}
								}

								// Add any more available xsl:output-character mappings from within the 
								// child information of xsl:character-map element, to CharacterMapConfig 
								// object.
								ElemTemplateElement elemTemplateElem = elemCharacterMap.getFirstChildElem();
								while ((elemTemplateElem != null) && (elemTemplateElem instanceof ElemOutputCharacter)) {								
									ElemOutputCharacter elemOutputCharacter = (ElemOutputCharacter)elemTemplateElem;
									Integer chrCodePoint = elemOutputCharacter.getCharacter();
									String str = elemOutputCharacter.getString();
									if (chrCodePoint != null) {
									   charMapConfig.put(chrCodePoint, str);
									}
									elemTemplateElem = elemTemplateElem.getNextSiblingElem();
								}
							}
							else {
								// Populate CharacterMapConfig object by traversing xsl:output-character child
								// elements within xsl:character-map element. 
								ElemTemplateElement elemTemplateElem = elemCharacterMap.getFirstChildElem();
								while ((elemTemplateElem != null) && (elemTemplateElem instanceof ElemOutputCharacter)) {								
									ElemOutputCharacter elemOutputCharacter = (ElemOutputCharacter)elemTemplateElem;
									Integer chrCodePoint = elemOutputCharacter.getCharacter();
									String str = elemOutputCharacter.getString();
									if (chrCodePoint != null) {
									   charMapConfig.put(chrCodePoint, str);
									}
									elemTemplateElem = elemTemplateElem.getNextSiblingElem();
								}
							}
						}
					}
				}
			}

			if (m_serializationHandler instanceof SerializerBase) {
				SerializerBase serializerBase = (SerializerBase)m_serializationHandler;
				serializerBase.setCharMapConfig(charMapConfig);
			}
		}			
	}
	
	/**
	 * Method definition, to check whether within an XPath expression, any XSL 
	 * stylesheet function call reference has a corresponding xsl:function 
	 * definition present within the stylesheet. 
	 * 
	 * @param xpathExpr				   An XPath expression object
	 * @param templList		           A TemplateList object containing all the compiled 
	 *                                 representations of XSL stylesheet templates.
	 *                                  
	 * @return
	 * @throws TransformerException                         
	 */
	private void checkXslFunctionDeclaration(Expression xpathExpr, TemplateList templList) throws TransformerException {	  

		if (xpathExpr instanceof XSL3ConstructorOrExtensionFunction) {
			XSL3ConstructorOrExtensionFunction func1 = (XSL3ConstructorOrExtensionFunction)xpathExpr;
			String localName = func1.getFunctionName();
			String namespaceUri = func1.getNamespace();			
			
			if ((namespaceUri != null) && !((Constants.S_EXTENSIONS_JAVA_URL).equals(namespaceUri) || (XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(namespaceUri) ||
				                                                                                      (XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(namespaceUri) || 
				                                                                                      (XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(namespaceUri) ||
				                                                                                      (XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(namespaceUri) ||
				                                                                                      (XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(namespaceUri))) {
				int funcArity = (func1.getArgVector()).size();
				QName qName = new QName(namespaceUri, localName);
				ElemTemplate elemTemplate = templList.getXslFunction(qName, funcArity);
				if (elemTemplate == null) {
					throw new TransformerException("XPST0017 : An XSL stylesheet function call " + qName.toString() + " referred within "
							                                                                     + "an XPath expression, doesn't have a corresponding "
							                                                                     + "XSL function definition within the stylesheet.", 
							                                                                     xpathExpr.getExpressionOwner()); 
				}
			}
		} 
		else if (xpathExpr instanceof XPathOperator) {
			XPathOperator opnExpr = (XPathOperator)xpathExpr;
			Expression leftOperand = opnExpr.getLeftOperand();
			Expression rightOperand = opnExpr.getRightOperand();			
			checkXslFunctionDeclaration(leftOperand, templList);
			checkXslFunctionDeclaration(rightOperand, templList);
		}
	}
	
	/**
	 * Method definition, to do depth first traversal of an XSL stylesheet 
	 * compiled styleheet object tree, starting from StylesheetRoot object 
	 * and updates attribute xpath-default-namespace's value of each node 
	 * from value of its parent node, if the node doesn't have attribute 
	 * 'xpath-default-namespace' specified. 
	 * 
	 * @param elemTemplateElem						An XSL stylesheet supplied node from where
	 *                                              the stylesheet traversal starts.
	 * @param xpathDefaultNamespace                 Value of attribute 'xpath-default-namespace'
	 *                                              of the supplied node. 
	 */
	private void updateXPathDefaultNamespace(ElemTemplateElement elemTemplateElem, String xpathDefaultNamespace) 
			                                                                                                   throws javax.xml.transform.TransformerException {
		
		  if ("".equals(xpathDefaultNamespace)) {
			 xpathDefaultNamespace = null;  
		  }
		  
		  if (elemTemplateElem != null) {		  
			  ElemTemplateElement xslElem = elemTemplateElem; 
			  while (xslElem != null) {
				  if (xslElem instanceof ElemLiteralResult) {
					  if (((ElemLiteralResult)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemLiteralResult)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemLiteralResult)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemVariable) {
					  if (((ElemVariable)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemVariable)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemVariable)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemTemplate) {
					  ElemTemplate elemTemplate = (ElemTemplate)xslElem;
					  if (elemTemplate.getXpathDefaultNamespace() == null) {
						  elemTemplate.setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = elemTemplate.getXpathDefaultNamespace();  
					  }
					  
					  XPath matchXPath = elemTemplate.getMatch();
					  if ((matchXPath != null) && (xpathDefaultNamespace != null)) {
						 String xpathPatternStr = matchXPath.getPatternString();
						 XPathContext xctxt = getXPathContext();
						 SourceLocator srcLocator = xctxt.getSAXLocator();
						 
						 /**
						  * XPath parse of xsl:template instruction's 'match' attribute
						  * value again, to consider xpath-default-namespace value available
						  * within an XSL stylesheet.
						  */
						                          
						 if (!"/".equals(xpathPatternStr)) {
							 /**
							  * For XPath pattern strings that start with character '/'
							  * (for e.g, '/abc'), consider an XPath pattern string 'abc'
							  * instead to be parsed.
							  */
							 xpathPatternStr = ((xpathPatternStr.startsWith("/")) ? xpathPatternStr.substring(1) : 
								                                                                            xpathPatternStr);
							 if (srcLocator == null) {
								srcLocator = (SourceLocator)elemTemplate;
							 }							 
							 
							 matchXPath = new XPath(xpathPatternStr, srcLocator, xctxt.getNamespaceContext(), 
									                                                                        XPath.MATCH, null, xpathDefaultNamespace);
							 elemTemplate.setMatch(matchXPath);

							 // Modify XPath pattern hashtable, with the modified xsl:template object						 
							 TemplateList xslTemplateList = m_stylesheetRoot.getTemplateListComposed();
							 Hashtable patternTable = xslTemplateList.getPatternTable();						 
							 Expression matchExpr = matchXPath.getExpression();
							 if (matchExpr instanceof StepPattern) {
								 StepPattern stepPattern = (StepPattern)matchExpr;
								 String targetStr = stepPattern.getTargetString();								 
								 TemplateSubPatternAssociation templatePatternAssocPrev = (TemplateSubPatternAssociation)(patternTable.get(targetStr));
								 if (templatePatternAssocPrev != null) {
									 ElemTemplate elemTemplate2 = templatePatternAssocPrev.getTemplate();
									 elemTemplate2.setMatch(matchXPath);
									 TemplateSubPatternAssociation templatePatternAssocNew = new TemplateSubPatternAssociation(elemTemplate2, stepPattern, targetStr);
									 templatePatternAssocPrev = templatePatternAssocPrev.getNext();
									 while (templatePatternAssocPrev != null) {
										 elemTemplate2 = templatePatternAssocPrev.getTemplate();
										 elemTemplate2.setMatch(matchXPath);
										 TemplateSubPatternAssociation templatePatternAssoc2 = new TemplateSubPatternAssociation(elemTemplate2, stepPattern, targetStr);
										 templatePatternAssocNew.setNext(templatePatternAssoc2);									
										 templatePatternAssocPrev = templatePatternAssocPrev.getNext();									
									 }									 
									 
									 patternTable.put(targetStr, templatePatternAssocNew);
								 }
							 }
							 else if (matchExpr instanceof UnionPattern) {
								 UnionPattern xpathUnionPattern = (UnionPattern)matchExpr;
								 StepPattern[] stepPatternArr = xpathUnionPattern.getPatterns();
								 for (int i = 0; i < stepPatternArr.length; i++) {
									 StepPattern stepPattern = (StepPattern)stepPatternArr[i];
									 String targetStr = stepPattern.getTargetString();
									 TemplateSubPatternAssociation templatePatternAssoc = new TemplateSubPatternAssociation(elemTemplate, 
											                                                                                          stepPattern, targetStr);									 									 
									 patternTable.put(targetStr, templatePatternAssoc);
								 }
							 }
						 }
					  }
				  }				  
				  else if (xslElem instanceof ElemFunction) {
					  if (((ElemFunction)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemFunction)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemFunction)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemApplyTemplates) {
					  if (((ElemApplyTemplates)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemApplyTemplates)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemApplyTemplates)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemCallTemplate) {
					  if (((ElemCallTemplate)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemCallTemplate)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemCallTemplate)xslElem).getXpathDefaultNamespace();  
					  }
				  }				  
				  else if (xslElem instanceof ElemForEach) {
					  if (((ElemForEach)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemForEach)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemForEach)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemPerformSort) {
					  if (((ElemPerformSort)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemPerformSort)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemPerformSort)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemForEachGroup) {
					  ElemForEachGroup elemForEachGroup = (ElemForEachGroup)xslElem;
					  if (elemForEachGroup.getXpathDefaultNamespace() == null) {
						  elemForEachGroup.setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = elemForEachGroup.getXpathDefaultNamespace();  
					  }					  
				  }
				  else if (xslElem instanceof ElemIterate) {
					  if (((ElemIterate)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemIterate)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemIterate)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemValueOf) {
					  if (((ElemValueOf)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemValueOf)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemValueOf)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemCopyOf) {
					  if (((ElemCopyOf)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemCopyOf)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemCopyOf)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemCopy) {
					  if (((ElemCopy)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemCopy)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemCopy)xslElem).getXpathDefaultNamespace();  
					  }
				  }					  
				  else if (xslElem instanceof ElemChoose) {
					  if (((ElemChoose)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemChoose)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemChoose)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemWhen) {
					  if (((ElemWhen)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemWhen)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemWhen)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemOtherwise) {
					  if (((ElemOtherwise)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemOtherwise)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemOtherwise)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemIf) {
					  if (((ElemIf)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemIf)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemIf)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemSequence) {
					  if (((ElemSequence)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemSequence)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemSequence)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemNumber) {
					  ElemNumber elemNumber = (ElemNumber)xslElem;
					  if (elemNumber.getXpathDefaultNamespace() == null) {
						  elemNumber.setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = elemNumber.getXpathDefaultNamespace();  
					  }
					  					  
					  if (xpathDefaultNamespace != null) {
						  // Recompile xsl:number instruction attribute's 'count' and 'from' 
						  // XPath patterns if applicable, using xpath-default-namespace information.  
						  XPath countXPath = elemNumber.getCount();						  
						  if (countXPath != null) {
							  String xpathPatternStr = countXPath.getPatternString();
							  XPathContext xctxt = getXPathContext();
							  SourceLocator srcLocator = xctxt.getSAXLocator();
							  countXPath = new XPath(xpathPatternStr, srcLocator, xctxt.getNamespaceContext(), XPath.MATCH, null, xpathDefaultNamespace);
							  elemNumber.setCount(countXPath); 
						  }
						  
						  XPath fromXPath = elemNumber.getFrom();
						  if (fromXPath != null) {
							  String xpathPatternStr = fromXPath.getPatternString();
							  XPathContext xctxt = getXPathContext();
							  SourceLocator srcLocator = xctxt.getSAXLocator();
							  fromXPath = new XPath(xpathPatternStr, srcLocator, xctxt.getNamespaceContext(), XPath.MATCH, null, xpathDefaultNamespace);
							  elemNumber.setCount(fromXPath); 
						  }
					  }
				  }
				  else if (xslElem instanceof ElemText) {
					  if (((ElemText)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemText)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemText)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemAttribute) {
					  if (((ElemAttribute)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemAttribute)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemAttribute)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemElement) {
					  if (((ElemElement)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemElement)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemElement)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemComment) {
					  if (((ElemComment)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemComment)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemComment)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemPI) {
					  if (((ElemPI)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemPI)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemPI)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemAnalyzeString) {
					  if (((ElemAnalyzeString)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemAnalyzeString)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemAnalyzeString)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemMatchingSubstring) {
					  if (((ElemMatchingSubstring)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemMatchingSubstring)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemMatchingSubstring)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemNonMatchingSubstring) {
					  if (((ElemNonMatchingSubstring)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemNonMatchingSubstring)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemNonMatchingSubstring)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemTry) {
					  if (((ElemTry)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemTry)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemTry)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemCatch) {
					  if (((ElemCatch)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemCatch)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemCatch)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemMessage) {
					  if (((ElemMessage)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemMessage)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemMessage)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemAssert) {
					  if (((ElemAssert)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemAssert)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemAssert)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemNextMatch) {
					  if (((ElemNextMatch)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemNextMatch)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemNextMatch)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemMap) {
					  if (((ElemMap)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemMap)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemMap)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemMapEntry) {
					  if (((ElemMapEntry)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemMapEntry)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemMapEntry)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  else if (xslElem instanceof ElemWithParam) {
					  if (((ElemWithParam)xslElem).getXpathDefaultNamespace() == null) {
						  ((ElemWithParam)xslElem).setXpathDefaultNamespace(xpathDefaultNamespace);
					  }
					  else {
						  xpathDefaultNamespace = ((ElemWithParam)xslElem).getXpathDefaultNamespace();  
					  }
				  }
				  
				  ElemTemplateElement elemTemplateChild = xslElem.getFirstChildElem();
				  updateXPathDefaultNamespace(elemTemplateChild, xpathDefaultNamespace);
				  
				  xslElem = xslElem.getNextSiblingElem();
			  }		 
		  }
	  }
	
	  /**
	   * Method definition, to update XSL expand-text value on stylesheet elements.
	   * 
	   * @param elemTemplateElem									The supplied ElemTemplateElement 
	   *                                                            object.                                    
	   * @param expandText											The supplied XSL expand-text value
	   * @throws javax.xml.transform.TransformerException
	   */
	  private void updateExpandTextAttrValue(ElemTemplateElement elemTemplateElem, boolean expandText) 
			                                                                                         throws javax.xml.transform.TransformerException {

		  if (elemTemplateElem != null) {		  
			  ElemTemplateElement xslElem = elemTemplateElem; 
			  while (xslElem != null) {
				  if (xslElem instanceof ElemVariable) {
					  if (!(((ElemVariable)xslElem).getExpandTextDeclared())) {
						  ((ElemVariable)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemVariable)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemTemplate) {
					  if (!(((ElemTemplate)xslElem).getExpandTextDeclared())) {
						  ((ElemTemplate)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemTemplate)xslElem).getExpandText();  
					  }
				  }				  
				  else if (xslElem instanceof ElemFunction) {
					  if (!(((ElemFunction)xslElem).getExpandTextDeclared())) {
						  ((ElemFunction)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemFunction)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemApplyTemplates) {
					  if (!(((ElemApplyTemplates)xslElem).getExpandTextDeclared())) {
						  ((ElemApplyTemplates)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemApplyTemplates)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemCallTemplate) {
					  if (!(((ElemCallTemplate)xslElem).getExpandTextDeclared())) {
						  ((ElemCallTemplate)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemCallTemplate)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemForEach) {
					  if (!(((ElemForEach)xslElem).getExpandTextDeclared())) {
						  ((ElemForEach)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemForEach)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemPerformSort) {
					  if (!(((ElemPerformSort)xslElem).getExpandTextDeclared())) {
						  ((ElemPerformSort)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemPerformSort)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemForEachGroup) {
					  if (!(((ElemForEachGroup)xslElem).getExpandTextDeclared())) {
						  ((ElemForEachGroup)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemForEachGroup)xslElem).getExpandText();  
					  }					  
				  }
				  else if (xslElem instanceof ElemIterate) {
					  if (!(((ElemIterate)xslElem).getExpandTextDeclared())) {
						  ((ElemIterate)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemIterate)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemValueOf) {
					  if (!(((ElemValueOf)xslElem).getExpandTextDeclared())) {
						  ((ElemValueOf)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemValueOf)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemCopyOf) {
					  if (!(((ElemCopyOf)xslElem).getExpandTextDeclared())) {
						  ((ElemCopyOf)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemCopyOf)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemCopy) {
					  if (!(((ElemCopy)xslElem).getExpandTextDeclared())) {
						  ((ElemCopy)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemCopy)xslElem).getExpandText();  
					  }
				  }	
				  else if (xslElem instanceof ElemLiteralResult) {
					  if (!(((ElemLiteralResult)xslElem).getExpandTextDeclared())) {
						  ((ElemLiteralResult)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemLiteralResult)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemChoose) {
					  if (!(((ElemChoose)xslElem).getExpandTextDeclared())) {
						  ((ElemChoose)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemChoose)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemWhen) {
					  if (!(((ElemWhen)xslElem).getExpandTextDeclared())) {
						  ((ElemWhen)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemWhen)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemOtherwise) {
					  if (!(((ElemOtherwise)xslElem).getExpandTextDeclared())) {
						  ((ElemOtherwise)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemOtherwise)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemIf) {
					  if (!(((ElemIf)xslElem).getExpandTextDeclared())) {
						  ((ElemIf)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemIf)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemSequence) {
					  if (!(((ElemSequence)xslElem).getExpandTextDeclared())) {
						  ((ElemSequence)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemSequence)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemNumber) {
					  if (!(((ElemNumber)xslElem).getExpandTextDeclared())) {
						  ((ElemNumber)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemNumber)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemText) {
					  if (!(((ElemText)xslElem).getExpandTextDeclared())) {
						  ((ElemText)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemText)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemAttribute) {
					  if (!(((ElemAttribute)xslElem).getExpandTextDeclared())) {
						  ((ElemAttribute)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemAttribute)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemElement) {
					  if (!(((ElemElement)xslElem).getExpandTextDeclared())) {
						  ((ElemElement)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemElement)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemComment) {
					  if (!(((ElemComment)xslElem).getExpandTextDeclared())) {
						  ((ElemComment)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemComment)xslElem).getExpandText();  
					  }
				  }				  
				  else if (xslElem instanceof ElemPI) {
					  if (!(((ElemPI)xslElem).getExpandTextDeclared())) {
						  ((ElemPI)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemPI)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemAnalyzeString) {
					  if (!(((ElemAnalyzeString)xslElem).getExpandTextDeclared())) {
						  ((ElemAnalyzeString)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemAnalyzeString)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemMatchingSubstring) {
					  if (!(((ElemMatchingSubstring)xslElem).getExpandTextDeclared())) {
						  ((ElemMatchingSubstring)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemMatchingSubstring)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemNonMatchingSubstring) {
					  if (!(((ElemNonMatchingSubstring)xslElem).getExpandTextDeclared())) {
						  ((ElemNonMatchingSubstring)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemNonMatchingSubstring)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemTry) {
					  if (!(((ElemTry)xslElem).getExpandTextDeclared())) {
						  ((ElemTry)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemTry)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemCatch) {
					  if (!(((ElemCatch)xslElem).getExpandTextDeclared())) {
						  ((ElemCatch)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemCatch)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemMessage) {
					  if (!(((ElemMessage)xslElem).getExpandTextDeclared())) {
						  ((ElemMessage)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemMessage)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemAssert) {
					  if (!(((ElemAssert)xslElem).getExpandTextDeclared())) {
						  ((ElemAssert)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemAssert)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemNextMatch) {
					  if (!(((ElemNextMatch)xslElem).getExpandTextDeclared())) {
						  ((ElemNextMatch)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemNextMatch)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemMap) {
					  if (!(((ElemMap)xslElem).getExpandTextDeclared())) {
						  ((ElemMap)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemMap)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemMapEntry) {
					  if (!(((ElemMapEntry)xslElem).getExpandTextDeclared())) {
						  ((ElemMapEntry)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemMapEntry)xslElem).getExpandText();  
					  }
				  }
				  else if (xslElem instanceof ElemParam) {
					  if (!(((ElemParam)xslElem).getExpandTextDeclared())) {
						  ((ElemParam)xslElem).setExpandText(expandText);
					  }
					  else {
						  expandText = ((ElemParam)xslElem).getExpandText();  
					  }
				  }

				  ElemTemplateElement elemTemplateChild = xslElem.getFirstChildElem();
				  updateExpandTextAttrValue(elemTemplateChild, expandText);

				  xslElem = xslElem.getNextSiblingElem();
			  }		 
		 }
   }
	  
   /**
    * Method definition, to do XSL "expand-text" processing error handling.
    * 
    * An XSL "expand-text" before processing, cannot produce an XML element between 
    * open and closing "expand-text" curly braces.
    * 	  
    * @param t									 The context ElemTemplateElement object instance
    * @throws TransformerException
    */
   private void expandTextErrorHandling(ElemTemplateElement t) throws TransformerException {
	   List<Object> list1 = new ArrayList<Object>();    			
	   boolean isExpandText = t.getExpandTextValue(t.getParentElem());
	   if ((t instanceof ElemLiteralResult) && isExpandText) {
		   // Checking whether, during XSL expand-text processing, open and closing 
		   // curly braces contain XML elements which is an XSL stylesheet error.
		   ElemLiteralResult lre = (ElemLiteralResult)t;
		   ElemTemplateElement elem1 = lre.getFirstChildElem();
		   while (elem1 != null) {
			   if (elem1 instanceof ElemTextLiteral) {
				   char[] chars = ((ElemTextLiteral)elem1).getChars();    				      
				   String strValue = String.valueOf(chars);
				   list1.add(strValue);
			   }
			   else {
				   list1.add(elem1);
			   }

			   elem1 = elem1.getNextSiblingElem();
		   }

		   int size1 = list1.size();
		   if (size1 >= 3) {
			   for (int i = 0; i < size1; i++) {
				   Object obj1 = list1.get(i);
				   if ((obj1 instanceof String) && ((String)obj1).endsWith("{")) {
					   if (((i + 1) < size1) && ((i + 2) < size1)) {
						   Object obj2 = list1.get(i + 2);
						   if (((obj2 instanceof String) && ((String)obj2).startsWith("}")) && 
																							   ((list1.get(i + 1) instanceof ElemLiteralResult) || 
																									   (list1.get(i + 1) instanceof ElemElement))) {
							   ElemTemplateElement elemTemplateElement = (ElemTemplateElement)(list1.get(i + 1));
							   throw new TransformerException("XPST0003 : No XML elements are allowed within a pair of open and closing "
																												   + "curly braces while processing string value "
																												   + "using XSL 'expand-text' attribute set to true/yes.", elemTemplateElement);
						   }
					   }
				   }
			   }
		   }
	     }
	  }

      public boolean getInitContextItemAvailable() {
	     return m_init_ctxt_item_available;
      }

      public void setInitContextItemAvailable(boolean initCtxtItemAvailable) {
	     this.m_init_ctxt_item_available = initCtxtItemAvailable;
      }

}  // end TransformerImpl class

