/*
 * Copyright (C) 2025  Linked Ideal LLC.[https://linked-ideal.com/]
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ideal.linked.toposoid.sentence.transformer.neo4j

import com.ideal.linked.toposoid.common.TransversalState
import com.ideal.linked.toposoid.knowledgebase.regist.model._
import com.ideal.linked.toposoid.protocol.model.neo4j.Neo4jRecords
import com.ideal.linked.toposoid.protocol.model.parser.{KnowledgeForParser, KnowledgeSentenceSetForParser}
import com.ideal.linked.toposoid.sentence.transformer.neo4j.TestUtilsEx.getAnalyzedPropositionSet
//import io.jvm.uuid.UUID
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.{BeforeAndAfter, BeforeAndAfterAll}
import play.api.libs.json.Json
import com.ideal.linked.common.DeploymentConverter.conf
import com.ideal.linked.toposoid.common.security.RsaUtils
import com.ideal.linked.toposoid.protocol.model.redis.KeyValueStoreInfo
import com.ideal.linked.toposoid.common.ToposoidUtils

class Sentence2Neo4JTransformerTableEnglishTest extends AnyFlatSpec with BeforeAndAfter with BeforeAndAfterAll {

  val apiToken = "hauApeYNdWgUg4Td0mT38d/TKx1hWX2QdbRc2kXPRi7iYIW9X+SmhnmivFuiPsLNOzaeIDPCpopZaMQE8JCkAA=="
  val transversalStateOnInitialState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = RsaUtils.encrypt("ossuser"+apiToken))
  val transversalState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = apiToken)
  val transversalStateStr = Json.toJson(transversalState).toString

  before {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def beforeAll(): Unit = {
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "getData",
      transversalStateOnInitialState)    
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def afterAll(): Unit = {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "removeData",
      transversalState)    
  }
  
  "The list of local claim tables" should "be properly registered in the knowledge database and searchable." in {
    val reference1 = Reference(url = "http://xxx/yyy.tsv", surface = "Figure1", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceTable1 = TableReference(reference = reference1)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForTable1 = KnowledgeForTable(featureId1, referenceTable1)

    val reference2 = Reference(url = "http://xxx/zzz.tsv", surface = "Figure2", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceTable2 = TableReference(reference = reference2)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForTable2 = KnowledgeForTable(featureId2, referenceTable2)


    val knowledgeList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure1.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable1))),
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure2.", "en_US" ,"{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable2)))
    )

    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState),transversalState)

    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/yyy.tsv'})-[:TableEdge]->(:ClaimNode{surface:'Figure1'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/zzz.tsv'})-[:TableEdge]->(:ClaimNode{surface:'Figure2'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)
  }

  "The list of local premise and claim images" should "be properly registered in the knowledge database and searchable." in {
    val reference1 = Reference(url = "http://xxx/yyy.tsv", surface = "Figure1", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceTable1 = TableReference(reference = reference1)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForTable1 = KnowledgeForTable(featureId1, referenceTable1)

    val reference2 = Reference(url = "http://xxx/zzz.tsv", surface = "Figure2", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceTable2 = TableReference(reference = reference2)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForTable2 = KnowledgeForTable(featureId2, referenceTable2)


    val knowledgePremiseList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure1.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable1))),
    )

    val knowledgeClaimList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure2.", "en_US" ,"{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable2)))
    )

    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(knowledgePremiseList, List.empty[PropositionRelation], knowledgeClaimList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState),transversalState)

    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/yyy.tsv'})-[:TableEdge]->(:PremiseNode{surface:'Figure1'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/zzz.tsv'})-[:TableEdge]->(:ClaimNode{surface:'Figure2'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

  "The list of semi-global claim images" should "be properly registered in the knowledge database and searchable." in {

    val reference1 = Reference(url = "http://xxx/yyy.tsv", surface = "Figure1", surfaceIndex = 3, isWholeSentence = true, originalUrlOrReference = "")
    val referenceTable1 = TableReference(reference = reference1)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForTable1 = KnowledgeForTable(featureId1, referenceTable1)

    val reference2 = Reference(url = "http://xxx/zzz.tsv", surface = "Figure2", surfaceIndex = 3, isWholeSentence = true, originalUrlOrReference = "")
    val referenceTable2 = TableReference(reference = reference2)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForTable2 = KnowledgeForTable(featureId2, referenceTable2)


    val knowledgeList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure1.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable1))),
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure2.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable2)))
    )

    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)

    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/yyy.tsv'})-[:TableEdge]->(:SemiGlobalClaimNode{sentence:'This is a Figure1.'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/zzz.tsv'})-[:TableEdge]->(:SemiGlobalClaimNode{sentence:'This is a Figure2.'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

  "The list of semi-global premise and claim images" should "be properly registered in the knowledge database and searchable." in {

    val reference1 = Reference(url = "http://xxx/yyy.tsv", surface = "Figure1", surfaceIndex = 3, isWholeSentence = true, originalUrlOrReference = "")
    val referenceTable1 = TableReference(reference = reference1)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForTable1 = KnowledgeForTable(featureId1, referenceTable1)

    val reference2 = Reference(url = "http://xxx/zzz.tsv", surface = "Figure2", surfaceIndex = 3, isWholeSentence = true, originalUrlOrReference = "")
    val referenceTable2 = TableReference(reference = reference2)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForTable2 = KnowledgeForTable(featureId2, referenceTable2)


    val knowledgePremiseList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure1.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable1))),
    )

    val knowledgeClaimList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("This is a Figure2.", "en_US", "{}", false, List.empty[KnowledgeForImage], List(knowledgeForTable2)))
    )
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(knowledgePremiseList, List.empty[PropositionRelation], knowledgeClaimList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)


    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/yyy.tsv'})-[:TableEdge]->(:SemiGlobalPremiseNode{sentence:'This is a Figure1.'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:TableNode{url:'http://xxx/zzz.tsv'})-[:TableEdge]->(:SemiGlobalClaimNode{sentence:'This is a Figure2.'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

}
