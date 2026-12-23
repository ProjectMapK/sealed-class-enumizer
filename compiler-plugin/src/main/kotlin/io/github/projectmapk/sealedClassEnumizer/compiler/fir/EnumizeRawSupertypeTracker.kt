// ClassIdBasedLocality: 候補 ClassId はシンボル取得前に構成されるため、symbol provider へ照会しない
// 判定（local の除外）を ClassId 自身で行う必要がある
@file:OptIn(SymbolInternals::class, ClassIdBasedLocality::class)

package io.github.projectmapk.sealedClassEnumizer.compiler.fir

import io.github.projectmapk.sealedClassEnumizer.compiler.EnumizeNames
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.FirImport
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.moduleVisibilityChecker
import org.jetbrains.kotlin.fir.resolve.providers.firProvider
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.defaultImportsProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeAliasSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.coneTypeSafe
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.ClassIdBasedLocality
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

// raw supertype ref の追跡（docs/コンパイラプラグイン設計01.md §6.1）。フェーズ非依存の純関数として実装する
// （COMPILER_REQUIRED_ANNOTATIONS までに確定する情報だけを入力とし、同一入力に常に同一の答えを返す。
// 解決済み ref も受け付けるため SUPER_TYPES 以降からも同じ機構で辿れる）。
// 階層判定の答えは SUPER_TYPES 中にコンパイラ側へ固定されるため、raw で追えない表記は後から
// 解決済み型で正すことができず階層判定ごと欠落する（docs/コンパイラプラグイン設計01.md §3・§6.2）
class EnumizeRawSupertypeTracker(private val session: FirSession) {

    fun isHierarchyCandidate(classSymbol: FirRegularClassSymbol): Boolean =
        findEnumizeBase(classSymbol) != null

    fun findEnumizeBase(classSymbol: FirRegularClassSymbol): FirRegularClassSymbol? =
        findEnumizeBaseAmong(supertypeClassSymbols(classSymbol), mutableSetOf(classSymbol.classId))

    // 解決済み supertype として与えられたクラス群を起点に基底を探す
    // （computeAdditionalSupertypes が受け取る resolvedSupertypes 用の入口）
    fun findEnumizeBaseAmong(superSymbols: List<FirRegularClassSymbol>): FirRegularClassSymbol? =
        findEnumizeBaseAmong(superSymbols, mutableSetOf())

    // supertype グラフ上で targetClassId へ到達できるか（Enumized の間接継承検出などの汎用到達判定）
    fun reachesSupertype(classSymbol: FirRegularClassSymbol, targetClassId: ClassId): Boolean =
        reachesSupertype(classSymbol, targetClassId, LinkedHashSet())

    // 述語はソース宣言にしかマッチしないため、IC ラウンド外のファイル由来（前ラウンドの
    // メタデータからの逆直列化）はアノテーションの直接照合（hasResolvedEnumizeAnnotation）で
    // 判定する（Retention が BINARY のため残る）
    fun isEnumizeBase(symbol: FirRegularClassSymbol): Boolean =
        session.predicateBasedProvider.matches(EnumizePredicates.ENUMIZE, symbol.fir) ||
            hasResolvedEnumizeAnnotation(symbol)

    // 解決済みアノテーションからの @Enumize 照合。未解決の型参照は許容して読み飛ばす —
    // 本判定は SUPER_TYPES 中にも呼ばれ、その時点のソース宣言には型未解決のアノテーション
    // （述語登録済みのアノテーションと組み込みの compiler-required 以外の任意の
    // ユーザーアノテーション）が付きうる。標準の hasAnnotation は未解決参照の coneType 取得で
    // ICE になるため使えない。読み飛ばしが安全なのは、ソース由来の @Enumize は typealias 表記を除き
    // COMPILER_REQUIRED_ANNOTATIONS で解決済み（述語登録の効果）であるため。
    // typealias 表記の @Enumize は述語索引（typealias 展開前）に載らず、生成フェーズでは
    // 未解決のため基底と認識されない（＝生成なし）。CHECKERS では解決済みとなり本照合が真になるため、
    // その差分を ENUMIZE_ALIASED_ANNOTATION がエラーとして検出する（docs/コンパイラプラグイン設計01.md §7.2）
    fun hasResolvedEnumizeAnnotation(symbol: FirRegularClassSymbol): Boolean =
        symbol.fir.annotations.any { annotation ->
            annotation.annotationTypeRef
                .coneTypeSafe<ConeClassLikeType>()
                ?.let(::expandedClassId) == EnumizeNames.ENUMIZE_ANNOTATION_CLASS_ID
        }

    fun isRawSealed(symbol: FirRegularClassSymbol): Boolean =
        symbol.rawStatus.modality == Modality.SEALED

    fun supertypeClassSymbols(classSymbol: FirRegularClassSymbol): List<FirRegularClassSymbol> =
        classSymbol.fir.superTypeRefs.mapNotNull { ref ->
            classLikeSymbol(referencedClassId(ref, classSymbol))?.expandAliases()
        }

    fun resolveClassSymbol(classId: ClassId?): FirRegularClassSymbol? =
        classLikeSymbol(classId) as? FirRegularClassSymbol

    private fun classLikeSymbol(classId: ClassId?): FirClassLikeSymbol<*>? {
        if (classId == null || classId.isLocal) return null
        return session.symbolProvider.getClassLikeSymbolByClassId(classId)
    }

    // 生成型自身のシンボルがまだ無くても、別名を介さない参照は ClassId だけで照合できる
    fun expandedClassId(coneType: ConeKotlinType): ClassId? {
        val classId = coneType.classId ?: return null
        val symbol = classLikeSymbol(classId) ?: return classId
        return symbol.expandAliases()?.classId
    }

    fun resolveExpandedClassSymbol(coneType: ConeKotlinType): FirRegularClassSymbol? =
        classLikeSymbol(coneType.classId)?.expandAliases()

    // sealed 連鎖のみを上向きに辿り、最初に到達した @Enumize 基底を返す。
    // 基底の無い部分木は visited で記録して再訪しない（見つかった時点で即座に返るため、
    // 訪問済みは「探索し尽くして基底が無かった」ことを意味する）
    private fun findEnumizeBaseAmong(
        superSymbols: List<FirRegularClassSymbol>,
        visited: MutableSet<ClassId>,
    ): FirRegularClassSymbol? {
        for (superSymbol in superSymbols) {
            if (!isRawSealed(superSymbol)) continue
            if (isEnumizeBase(superSymbol)) return superSymbol
            if (!visited.add(superSymbol.classId)) continue
            val base = findEnumizeBaseAmong(supertypeClassSymbols(superSymbol), visited)
            if (base != null) return base
        }
        return null
    }

    private fun reachesSupertype(
        classSymbol: FirRegularClassSymbol,
        targetClassId: ClassId,
        visited: MutableSet<ClassId>,
    ): Boolean {
        if (!visited.add(classSymbol.classId)) return false
        return supertypeClassSymbols(classSymbol).any { superSymbol ->
            superSymbol.classId == targetClassId ||
                reachesSupertype(superSymbol, targetClassId, visited)
        }
    }

    // supertype と別名の展開先を同じ規則で読む。未解決の参照は宣言位置のスコープで解決する
    private fun referencedClassId(
        typeRef: FirTypeRef,
        useSite: FirClassLikeSymbol<*>,
    ): ClassId? =
        when (typeRef) {
            is FirResolvedTypeRef -> typeRef.coneType.classId
            is FirUserTypeRef -> userTypeRefClassId(typeRef, useSite)
            else -> null
        }

    // SUPER_TYPES 中は解決済みの ref でも、参照先の typealias 自身は未解決のことがある。
    // fullyExpandedType を呼ぶと未展開の結果が型にキャッシュされ、コンストラクタの可視性検査や
    // IR 生成まで残るため、ここでは宣言だけを辿る
    private fun FirClassLikeSymbol<*>.expandAliases(): FirRegularClassSymbol? {
        if (this is FirRegularClassSymbol) return this
        val visited = mutableSetOf<ClassId>()
        var current: FirClassLikeSymbol<*> = this
        while (current is FirTypeAliasSymbol) {
            if (!visited.add(current.classId)) return null
            val target = referencedClassId(current.fir.expandedTypeRef, current)
            current = classLikeSymbol(target) ?: return null
        }
        return current as? FirRegularClassSymbol
    }

    // 先頭の名前をスコープ順に解決し、残りをネスト分類子として畳む。ファイルの import は 1 度だけ引いて
    // 下流（スコープ順の解決）へ渡す
    private fun userTypeRefClassId(
        typeRef: FirUserTypeRef,
        useSite: FirClassLikeSymbol<*>,
    ): ClassId? {
        val parts = typeRef.qualifier.map { it.name }
        val firstName = parts.firstOrNull() ?: return null
        val lookup = TypeRefLookup(useSite, importsOf(useSite), parts.drop(1))
        // スコープ順で解決できない名前は FQN 表記として解釈する
        return scopeClassId(firstName, lookup) ?: qualifiedNameClassId(parts)
    }

    // 1 つの型参照を解決する文脈: 参照位置のクラス・そのファイルの import・先頭の名前に続くネスト部
    private class TypeRefLookup(
        val useSite: FirClassLikeSymbol<*>,
        val imports: List<FirImport>,
        val nestedParts: List<Name>,
    ) {
        // エイリアス付きの明示 import は、元の名前での参照を同一パッケージ・既定の import・star import から外す
        val aliasedNames: Set<FqName> =
            imports.filter { it.aliasName != null }.mapNotNullTo(HashSet()) { it.importedFqName }
    }

    // 名前解決のスコープ順に忠実な候補選択: 外側クラスの static scope（レキシカルに内側が優先）→
    // ファイルの明示 import → 同一パッケージのトップレベル → 名前を指定する既定の import → star import。
    // 各候補の採否はコンパイラ本体と同じ規則で決め（accepted）、最初に採れた候補で確定する
    // （外側候補への「ついで照会」はしない。名前を占有していれば typealias も候補確定）
    private fun scopeClassId(firstName: Name, lookup: TypeRefLookup): ClassId? {
        val inOuterScopes =
            generateSequence(lookup.useSite.classId.outerClassId) { it.outerClassId }
                .firstNotNullOfOrNull { staticScopeClassId(it, firstName, lookup) }
        return inOuterScopes
            ?: explicitlyImportedClassId(firstName, lookup)
            ?: samePackageClassId(firstName, lookup)
            ?: defaultSimpleImportedClassId(firstName, lookup)
            ?: starImportedClassId(firstName, lookup)
    }

    // 先頭の名前の候補 1 つを、コンパイラ本体の型解決と同じ規則で評価する: 残りのネスト部まで解決でき、
    // かつ参照位置から見える候補だけが採られ、そうでない候補は飛ばされて次の候補・次のスコープ段へ進む。
    // inheritedFrom は、候補が外側クラスの superclass のネスト分類子として届いた場合のその superclass
    private fun accepted(
        firstPart: ClassId,
        lookup: TypeRefLookup,
        inheritedFrom: ClassId?,
    ): ClassId? {
        val classId = lookup.nestedParts.fold(firstPart, ClassId::createNestedClassId)
        val symbol = classLikeSymbol(classId) ?: return null
        return classId.takeIf { isVisibleFrom(symbol, lookup.useSite, inheritedFrom) }
    }

    // 外側クラス 1 段の static scope。コンパイラが nested class の supertype 解決へ与えるスコープと同じ構成で、
    // 外側クラス自身のネスト分類子 → その companion のネスト分類子 → その superclass 連鎖のネスト分類子
    // （interface と companion の supertype は含まない）の順に、最初に採れた候補を返す。
    // 自前の生成 companion はネスト分類子を持たず、生成の前後で答えを変えないよう入力にしない
    private fun staticScopeClassId(outerId: ClassId, name: Name, lookup: TypeRefLookup): ClassId? {
        val nested = accepted(outerId.createNestedClassId(name), lookup, inheritedFrom = null)
        if (nested != null) return nested
        val outer = resolveClassSymbol(outerId) ?: return null
        val inCompanion =
            outer.companionObjectSymbol
                ?.takeUnless { it.isGeneratedByEnumize }
                ?.let {
                    accepted(it.classId.createNestedClassId(name), lookup, inheritedFrom = null)
                }
        return inCompanion ?: superclassNestedClassId(outer, name, lookup)
    }

    // superclass 連鎖の探索は各 superclass の supertype 解決を経て外側クラスの static scope を再び引くため、
    // 外側クラスが自身のネストクラス配下を継承する循環構成では同じクラスの探索へ再入する。
    // 探索中のクラスを控え、再入した探索は候補なしとして打ち切る（循環継承としてコンパイラ本体が診断する構成）
    private val superclassLookupsInProgress = HashSet<ClassId>()

    // superclass 連鎖を上向きに辿り、各 superclass のネスト分類子から最初に採れた候補を返す
    // （supertype ref は raw のままでも同じ機構で解決される）
    private fun superclassNestedClassId(
        symbol: FirRegularClassSymbol,
        name: Name,
        lookup: TypeRefLookup,
    ): ClassId? {
        if (!superclassLookupsInProgress.add(symbol.classId)) return null
        try {
            return supertypeClassSymbols(symbol)
                .filter { it.classKind != ClassKind.INTERFACE }
                .firstNotNullOfOrNull { superSymbol ->
                    val nested = superSymbol.classId.createNestedClassId(name)
                    accepted(nested, lookup, inheritedFrom = superSymbol.classId)
                        ?: superclassNestedClassId(superSymbol, name, lookup)
                }
        } finally {
            superclassLookupsInProgress.remove(symbol.classId)
        }
    }

    private fun importsOf(useSite: FirClassLikeSymbol<*>): List<FirImport> =
        containingFileOf(useSite)?.imports.orEmpty()

    private fun containingFileOf(symbol: FirClassLikeSymbol<*>): FirFile? =
        session.firProvider.getFirClassifierContainerFileIfAny(symbol)

    // 明示 import（エイリアス名による束縛を含む）がその名前へ束縛する分類子。
    // 同名の関数・プロパティだけを取り込む import は分類子を束縛せず、名前は後続のスコープ段で解決される
    private fun explicitlyImportedClassId(name: Name, lookup: TypeRefLookup): ClassId? =
        lookup.imports.firstNotNullOfOrNull { import ->
            import.importedFqName
                ?.takeIf { !import.isAllUnder && (import.aliasName ?: it.shortName()) == name }
                ?.let(::resolvableClassId)
                ?.let { accepted(it, lookup, inheritedFrom = null) }
        }

    private fun samePackageClassId(name: Name, lookup: TypeRefLookup): ClassId? =
        ClassId(lookup.useSite.classId.packageFqName, name)
            .takeUnless { it.asSingleFqName() in lookup.aliasedNames }
            ?.let { accepted(it, lookup, inheritedFrom = null) }

    // 既定の import のうち名前を指定するもの（JVM では Kotlin の組み込み型がこれに当たる）。
    // star import より優先されるため、star import した分類子が同名でも、その名前はこちらを指す
    private val defaultSimpleImports: Map<Name, List<FqName>> by lazy {
        val provider = session.defaultImportsProvider
        provider
            .getDefaultImports(includeLowPriorityImports = true)
            .filter { !it.isAllUnder && it.fqName !in provider.excludedImports }
            .map { it.fqName }
            .groupBy { it.shortName() }
    }

    private fun defaultSimpleImportedClassId(name: Name, lookup: TypeRefLookup): ClassId? =
        defaultSimpleImports[name].orEmpty().firstNotNullOfOrNull { fqName ->
            fqName
                .takeUnless { it in lookup.aliasedNames }
                ?.let(::resolvableClassId)
                ?.let { accepted(it, lookup, inheritedFrom = null) }
        }

    // star import（`import pkg.*`・`import pkg.Outer.*`）経由の名前。既定の import を除けば最後に効く
    // スコープ段であり、最初に採れた候補を返す
    private fun starImportedClassId(name: Name, lookup: TypeRefLookup): ClassId? =
        lookup.imports
            .filter { it.isAllUnder }
            .firstNotNullOfOrNull { import ->
                import.importedFqName
                    ?.child(name)
                    ?.takeUnless { it in lookup.aliasedNames }
                    ?.let(::resolvableClassId)
                    ?.let { accepted(it, lookup, inheritedFrom = null) }
            }

    // パッケージ名から書かれた参照（FQN 表記）
    private fun qualifiedNameClassId(parts: List<Name>): ClassId? {
        val fqName = parts.fold(FqName.ROOT) { name, part -> name.child(part) }
        return resolvableClassId(fqName)
    }

    // 別パッケージのネストした typealias も展開先が同じパッケージの sealed 型になりうる。
    // import・FQN とも、末尾からパッケージとクラスの境界を探す
    private fun resolvableClassId(fqName: FqName): ClassId? {
        var outer = fqName
        val nested = ArrayDeque<Name>()
        while (!outer.isRoot) {
            val topLevel = ClassId.topLevel(outer)
            if (resolvesToClassLike(topLevel)) {
                if (nested.isEmpty()) return topLevel
                return nested
                    .fold(topLevel, ClassId::createNestedClassId)
                    .takeIf(::resolvesToClassLike)
            }
            nested.addFirst(outer.shortName())
            outer = outer.parent()
        }
        return null
    }

    private fun resolvesToClassLike(classId: ClassId): Boolean = classLikeSymbol(classId) != null

    // 参照位置から見える宣言か。宣言自身に加えて、それを囲むクラスもすべて見えている必要がある。
    // 判定は宣言された可視性（raw な status）と宣言の位置（モジュール・ファイル・囲むクラス）だけで行い、
    // 解決フェーズに依らず同じ答えを返す
    private fun isVisibleFrom(
        symbol: FirClassLikeSymbol<*>,
        useSite: FirClassLikeSymbol<*>,
        inheritedFrom: ClassId?,
    ): Boolean =
        generateSequence(symbol) { it.classId.outerClassId?.let(::classLikeSymbol) }
            .all { isDeclarationVisibleFrom(it, useSite, inheritedFrom) }

    private fun isDeclarationVisibleFrom(
        symbol: FirClassLikeSymbol<*>,
        useSite: FirClassLikeSymbol<*>,
        inheritedFrom: ClassId?,
    ): Boolean {
        val owner = symbol.classId.outerClassId?.let(::memberVisibilityScopeOf)
        val useSiteModule = useSite.moduleData
        return when (val visibility = symbol.rawStatus.visibility) {
            Visibilities.Internal ->
                symbol.moduleData == useSiteModule ||
                    useSiteModule.session.moduleVisibilityChecker?.isInFriendModule(symbol.fir) ==
                        true
            Visibilities.Private,
            Visibilities.PrivateToThis ->
                symbol.moduleData == useSiteModule &&
                    if (owner == null) isDeclaredInSameFile(symbol, useSite)
                    else isInside(useSite, owner)
            // protected は、それを持つクラスの中と、サブクラスの中（superclass のネスト分類子として届く）から見える
            Visibilities.Protected ->
                owner != null && (owner == inheritedFrom || isInside(useSite, owner))
            // public と未確定（修飾子なし = public）のほか、Java のパッケージ可視性がここへ来る
            else ->
                visibility.visibleFromPackage(
                    useSite.classId.packageFqName,
                    symbol.classId.packageFqName,
                )
        }
    }

    // private / protected なメンバーが見える範囲の基点。companion のメンバーは、それを持つクラスの中から見える
    private fun memberVisibilityScopeOf(ownerId: ClassId): ClassId {
        val isCompanion = resolveClassSymbol(ownerId)?.rawStatus?.isCompanion == true
        return ownerId.outerClassId?.takeIf { isCompanion } ?: ownerId
    }

    private fun isDeclaredInSameFile(
        symbol: FirClassLikeSymbol<*>,
        useSite: FirClassLikeSymbol<*>,
    ): Boolean = containingFileOf(symbol)?.let { it == containingFileOf(useSite) } == true

    // 参照位置が owner の中（owner 自身の supertype の並びを含む）にあるか
    private fun isInside(useSite: FirClassLikeSymbol<*>, owner: ClassId): Boolean =
        generateSequence(useSite.classId) { it.outerClassId }.any { it == owner }
}
