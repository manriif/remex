/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.tests.generic

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.invocable.invoke
import remex.client.stdlib.dsl.Count
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.Last
import remex.client.stdlib.dsl.Sum
import remex.reference.OptionalReference
import remex.reference.StringReference
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.generic.dsl.Associate
import remex.tests.generic.dsl.Bagged
import remex.tests.generic.dsl.BoxLink
import remex.tests.generic.dsl.Boxes
import remex.tests.generic.dsl.ConfirmValue
import remex.tests.generic.dsl.Consume
import remex.tests.generic.dsl.CountBag
import remex.tests.generic.dsl.CountNullables
import remex.tests.generic.dsl.CountTokens
import remex.tests.generic.dsl.DescribeFilter
import remex.tests.generic.dsl.Duo
import remex.tests.generic.dsl.Each
import remex.tests.generic.dsl.EachThenNull
import remex.tests.generic.dsl.Echo
import remex.tests.generic.dsl.EntryOf
import remex.tests.generic.dsl.Filled
import remex.tests.generic.dsl.FirstOrNull
import remex.tests.generic.dsl.FirstPresent
import remex.tests.generic.dsl.Gather
import remex.tests.generic.dsl.GatherNotNull
import remex.tests.generic.dsl.Iterate
import remex.tests.generic.dsl.LinkToken
import remex.tests.generic.dsl.Linked
import remex.tests.generic.dsl.MaybeWrap
import remex.tests.generic.dsl.NextToken
import remex.tests.generic.dsl.NullableLink
import remex.tests.generic.dsl.Occurrences
import remex.tests.generic.dsl.Open
import remex.tests.generic.dsl.OpenAll
import remex.tests.generic.dsl.Pad
import remex.tests.generic.dsl.PairsToMap
import remex.tests.generic.dsl.PresentKeys
import remex.tests.generic.dsl.Relink
import remex.tests.generic.dsl.Repeat
import remex.tests.generic.dsl.Repeated
import remex.tests.generic.dsl.Resize
import remex.tests.generic.dsl.SecondOrNull
import remex.tests.generic.dsl.Serve
import remex.tests.generic.dsl.Store
import remex.tests.generic.dsl.Stream
import remex.tests.generic.dsl.Swap
import remex.tests.generic.dsl.Tags
import remex.tests.generic.dsl.Tokens
import remex.tests.generic.dsl.Tree
import remex.tests.generic.dsl.Twice
import remex.tests.generic.dsl.Unbox
import remex.tests.generic.dsl.Users
import remex.tests.generic.dsl.Visit
import remex.tests.generic.dsl.WithOther
import remex.tests.generic.dsl.Wrap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class GenericTest {

    // Each use of a generic model gives its type parameters their type.
    @Test
    fun directCalls() = generic { client ->
        val page = client.users()

        assertEquals(listOf("Ada", "Bob"), page.items.map { it.name })
        assertEquals("b", page.next)
        assertEquals(listOf("Cy"), client.users("b").items.map { it.name })
        assertEquals(listOf("a", "b"), client.tags().items)
        assertEquals(listOf(listOf(1, 2), listOf(3)), client.pages().items.map { it.items })
        assertEquals(5, client.boxed(5).value)
        assertEquals("x", client.unbox(Box("x")))

        val entry = client.entry()

        assertEquals("ada", entry.key)
        assertEquals(36, entry.value.age)
    }

    // Programs read and build generic models through their typed twins.
    @Test
    fun programs() = generic { client ->
        val adults by client.programs.creating(output = Int.adapter) {
            val page by Users()
            Return(page.Items.Count { it.Age GreaterThan Literal(17) })
        }

        assertEquals(1, adults())

        val unboxed by client.programs.creating(output = String.adapter) {
            // Box(value) would call the constructor of Box, which takes any value.
            Return(Unbox(Box.Reference(String.adapter, Literal("y"))))
        }

        assertEquals("y", unboxed())
    }

    // A program returns a generic model through the adapter its type arguments give.
    @Test
    fun programOutput() = generic { client ->
        val summary by client.programs.creating(output = Summary.Adapter(String.adapter)) {
            val page by Tags()
            Return(Summary(String.adapter, page.Items.First(), page.Items.Size))
        }

        val result = summary()

        assertEquals("a", result.first)
        assertEquals(2, result.count)
    }

    // A program returns a flow of models through the flow of their adapter.
    @Test
    fun programFlowOutput() = generic { client ->
        val summaries by client.programs.creating(
            output = Summary.Adapter(String.adapter).flow
        ) {
            Produce(Summary.Adapter(String.adapter)) { collector ->
                val page by Tags()

                For(page.Items) { _, tag ->
                    collector.Emit(Summary(String.adapter, tag, page.Items.Size))
                }
            }
        }

        assertEquals(listOf("a" to 2, "b" to 2), summaries().toList().map {
            it.first to it.count
        })
    }

    // Generic models below a nullable, a nullable type argument and a list.
    @Test
    fun placements() = generic { client ->
        assertEquals(null, client.maybe(empty = true))
        assertEquals(listOf(1), client.maybe(empty = false)?.items)
        assertEquals(listOf("a", null), client.nullableTags().items)
        assertEquals(listOf(2, 4), client.boxes(listOf(Box(1), Box(2))).map { it.value })
    }

    // A program takes a generic model through the adapter its type arguments give.
    @Test
    fun programInput() = generic { client ->
        val limited by client.programs.creating(Query.Adapter(String.adapter), Int.adapter) {
            query -> Return(query.Value.Length + query.Limit)
        }

        assertEquals(3 + 2, limited(Query("abc", 2)))
    }

    // A program takes and returns a generic model.
    @Test
    fun programInOut() = generic { client ->
        val adapter = Slot.Adapter(Int.adapter)

        val next by client.programs.creating(adapter, adapter) { slot ->
            Return(Slot(Int.adapter, slot.Value + Literal(1), slot.Label))
        }

        val result = next(Slot(1, "a"))

        assertEquals(2, result.value)
        assertEquals("a", result.label)
    }

    // A field typed by a nullable type parameter is absent or holds a value of its argument, a
    // builtin, a nullable type or a model, both ways.
    @Test
    fun nullableTypeParameter() = generic { client ->
        assertEquals(null, client.linked(1, null).next)
        assertEquals(2, client.linked(1, 2).next)

        val relinked = client.relink(Link(3, 4))

        assertEquals(4, relinked.value)
        assertEquals(3, relinked.next)
        assertEquals(-1, client.relink(Link(3, null)).value)

        val strings = client.nullableLink(null, "b")

        assertEquals(null, strings.value)
        assertEquals("b", strings.next)
        assertEquals(2, client.boxLink(empty = false).next?.value)
        assertEquals(null, client.boxLink(empty = true).next)
    }

    // Programs read such a field like an optional, and build one from null too.
    @Test
    fun nullableTypeParameterPrograms() = generic { client ->
        val sum by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val linked by Linked(value, value + Literal(1))
            val relinked by Relink(Link.Reference(Int.adapter, value, Null(Int)))
            val boxed by BoxLink(Literal(false))

            Return(linked.Next.OrElse(Literal(0)) + relinked.Value + boxed.Next.OrThrow().Value)
        }

        assertEquals(2 - 1 + 2, sum(1))
    }

    // The twin of a generic model keeps the adapters of its type arguments, so a field of a
    // nullable type parameter takes an untyped Null, laid out like Kotlin types it.
    @Test
    fun untypedNulls() = generic { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { value ->
            val link = Link.Reference(Int.adapter, value, Null)
            val same by link Equals Link.Reference(Int.adapter, value, Null)
            val relinked by Relink(link)
            val request = Request.Reference(String.adapter, Literal("r"), Null, Null)
            val text by same.ToString() + "," + link.ToString() + "," + relinked.Value.ToString()

            text + "," + request.ToString()
        }

        val expected = "true,Link(value=2, next=null),-1,Request(value=r, times=null, other=null)"
        assertEquals(expected, described(2))
    }

    // Two adapters of the same type are equal, so a direct call that builds its adapter in place
    // finds the program of an earlier call.
    @Test
    fun adapterEquality() = generic { client ->
        assertEquals(Box.Adapter(Int.adapter), Box.Adapter(Int.adapter))
        assertEquals(Box.Adapter(Int.adapter).hashCode(), Box.Adapter(Int.adapter).hashCode())
        assertNotEquals<Any>(Box.Adapter(Int.adapter), Box.Adapter(String.adapter))
        assertEquals(Box.Adapter(Int.adapter.flow), Box.Adapter(Int.adapter.flow))
        assertEquals(Int.adapter.flow.hashCode(), Int.adapter.flow.hashCode())
        assertNotEquals<Any>(Int.adapter.flow, String.adapter.flow)

        repeat(3) { index ->
            assertEquals(index, client.echo(Box.Adapter(Int.adapter), Box(index)).value)
        }
    }

    // A var of a generic model whose type argument is nullable holds Null before a value: the
    // adapter of the model is built from the one of the nullable argument.
    @Test
    fun nullOfNullableArgument() = generic { client ->
        val linked by client.programs.creating(Boolean.adapter, String.adapter) { given ->
            var link: OptionalReference<
                Link.Reference<String?, OptionalReference<StringReference>>
            > by Null

            If(given) { link = NullableLink(Literal("a"), Null) }

            link.Let { it.Value.OrElse(Literal("none")) }.OrElse(Literal("absent"))
        }

        assertEquals("a", linked(true))
        assertEquals("absent", linked(false))
    }

    // A list of values that are not null fills a place of nullable ones, like Kotlin's List<Point>
    // given as a List<Point?>, kept in a value first or written in place.
    @Test
    fun widenedLists() = generic { client ->
        val located by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val points = ListOf(Point(Literal(4), count), Point(Literal(5), count))
            val stored by FirstPresent(Point, points)
            val inline by FirstPresent(Point, ListOf(Point(Literal(6), count)))
            val place by stored.Let { it.X * Literal(10) + it.Y }.OrElse(Literal(-1))
            val keys by PresentKeys(Point, MapOf(Literal("a") To Point(count, count)))
            val first by inline.Let { it.X }.OrElse(Literal(-1))

            place + first * Literal(100) + keys.Size * Literal(1000)
        }

        assertEquals(42 + 600 + 1000, located(2))
    }

    // A generic function takes the adapter of each type argument, directly and in programs. The
    // server gives back the values it holds without knowing their types.
    @Test
    fun genericFunctions() = generic { client ->
        assertEquals(5, client.echo(Int.adapter, 5))
        assertEquals("a", client.echo(String.adapter, "a"))
        assertEquals(listOf("x", "x"), client.repeat(String.adapter, "x", 2))
        assertEquals(3, client.firstOrNull(Int.adapter, listOf(3, 4)))
        assertEquals(null, client.firstOrNull(Int.adapter, emptyList()))
        assertEquals(7, client.wrap(Int.adapter, 7).value)
        assertEquals("b", client.open(String.adapter, Box("b")))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val echoed by Echo(String.adapter, Literal("e"))
            val boxed by Wrap(Int.adapter, count)
            val opened by Open(Int.adapter, boxed)
            val items by Gather(String.adapter, count) { it.ToString() }

            val present by GatherNotNull(String.adapter, count) { index ->
                val item by If(index GreaterThan Literal(0)) {
                    Optional(index.ToString())
                }.Else {
                    Null
                }

                item
            }

            val repeated by Repeat(String.adapter, Literal("r"), count)

            val text = echoed + opened.ToString() + repeated.Size.ToString() + items.First()
            Return(text + present.Size.ToString() + present.First())
        }

        assertEquals("e22" + "0" + "11", described(2))
    }

    // A lambda takes values of a type parameter, nullable too, like a Kotlin lambda. The values
    // come from the server, which holds them as it got them.
    @Test
    fun lambdaValues() = generic { client ->
        val joined by client.programs.creating(Int.adapter, String.adapter) { count ->
            var text by ""
            val values by Gather(String.adapter, count) { it.ToString() }

            Each(String.adapter, values) { text += it }

            EachThenNull(String.adapter, values) { value ->
                text += value.OrElse(Literal("-"))
            }

            text
        }

        assertEquals("0101-", joined(2))
    }

    // A program passes the lists it builds where a function takes values of a type parameter, of
    // builtins or models, nullable too, like the lists the server gave it.
    @Test
    fun programLists() = generic { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            var text by ""

            Each(String.adapter, ListOf(Literal("a"), count.ToString())) { value ->
                text += value
            }

            val first by FirstOrNull(Int.adapter, ListOf(count, Literal(7)))
            val point by FirstOrNull(Point, ListOf(Point(count, Literal(3))))
            val present by FirstPresent(String.adapter, ListOf(Null, Literal("b")))
            val located by FirstPresent(Point, ListOf(Null, Point(Literal(4), count)))

            val sum by point.Let { it.X + it.Y }.OrElse(Literal(-1))
            val place by located.Let { it.X * Literal(10) + it.Y }.OrElse(Literal(-1))

            text + "," + first.OrElse(Literal(-1)).ToString() + "," + sum.ToString() + "," +
                present.OrElse(Literal("-")) + "," + place.ToString()
        }

        assertEquals("a2,2,5,b,42", described(2))
    }

    // A generic model holding a single value of its type parameter is the leaves of that value,
    // in a list of the program as anywhere.
    @Test
    fun genericModelLists() = generic { client ->
        val described by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val box by FirstOrNull(Box.Adapter(Int.adapter), ListOf(Box(Int.adapter, count)))
            val wrapped by Wrap(Int.adapter, count + Literal(1))
            val other by FirstOrNull(Box.Adapter(Int.adapter), ListOf(wrapped))
            val boxes = ListOf(Null, Box.Reference(Int.adapter, count))
            val present by FirstPresent(Box.Adapter(Int.adapter), boxes)

            box.OrThrow().Value * Literal(100) + other.OrThrow().Value * Literal(10) +
                present.OrThrow().Value
        }

        assertEquals(232, described(2))
    }

    // A list that a generic function returns holds its values like any list, so the stdlib reads
    // them, other functions take it, and the program adds its own values to it.
    @Test
    fun returnedLists() = generic { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val repeated by Repeat(String.adapter, Literal("x"), count)
            val mixed by repeated + ListOf(Literal("y"))
            val copy by repeated.ToMutableList()
            val boxes by Repeat(Box.Adapter(Int.adapter), Box.Reference(Int.adapter, count), count)

            copy.Add(Literal("z"))

            repeated.JoinToString() + "," + repeated.Contains(Literal("x")).ToString() + "," +
                mixed[2] + copy[2] + "," + Boxes(boxes).Size.ToString()
        }

        assertEquals("x, x,true,yz,2", described(2))
    }

    // A program's own list of models holding values of a type parameter fills a list of them,
    // since the server splits each element by the shapes of the type arguments.
    @Test
    fun programModelLists() = generic { client ->
        val opened = client.openAll(Point, listOf(Box(Point(1, 2)), Box(Point(3, 4))))

        assertEquals(listOf(1, 3), opened.map { it.x })

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val first = Box.Reference(Point, Point(count, Literal(3)))
            val second = Box.Reference(Point, Point(Literal(4), count))
            val points by OpenAll(Point, ListOf(first, second))
            val box = Box.Reference(Int.adapter, count)
            val repeated by Repeat(Box.Adapter(Int.adapter), box, count)
            val numbers by OpenAll(Int.adapter, repeated)
            val pairs = ListOf(Literal("a") To Point(count, count))
            val map by PairsToMap(String.adapter, Point, pairs)
            val found = map.Get(Literal("a")).Let { it.Y }.OrElse(Literal(-1))

            points.Size.ToString() + points[1].X.ToString() + "," + numbers.Sum().ToString() +
                "," + found.ToString()
        }

        assertEquals("24,4,2", described(2))
    }

    // A function takes several type parameters, each read by the shape of its own argument.
    @Test
    fun typeParameters() = generic { client ->
        val keys = listOf("a", "b")
        val associated = client.associate(String.adapter, Int.adapter, keys, listOf(1, 2))

        assertEquals(mapOf("a" to 1, "b" to 2), associated)

        val entry = client.entryOf(String.adapter, Point, "k", Point(1, 2))

        assertEquals("k", entry.key)
        assertEquals(2, entry.value.y)
        assertEquals("a" to 1, client.swap(Int.adapter, String.adapter, 1 to "a"))

        val described by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val keys by ListOf(Literal("a"), Literal("b"))
            val map by Associate(String.adapter, Point, keys, ListOf(Point(count, count)))
            val pair by EntryOf(Point, Int.adapter, Point(Literal(4), count), Literal(5))
            val swapped by Swap(Point, Int.adapter, Point(count, Literal(6)) To Literal(7))

            map.Get(Literal("a")).Let { it.X }.OrElse(Literal(-1)) * Literal(100) +
                pair.Key.X * Literal(10) + pair.Value + swapped.First * swapped.Second.Y
        }

        assertEquals(245 + 7 * 6, described(2))
    }

    // Values of a type parameter are equal when all their leaves are, and a generic model holds
    // them anywhere: behind its presence, or below itself.
    @Test
    fun genericValues() = generic { client ->
        val points = listOf(Point(1, 2), Point(1, 2), Point(3, 4))

        assertEquals(2, client.occurrences(Point, points, Point(1, 2)))
        assertEquals(1, client.maybeWrap(Point, Point(1, 2), empty = false)?.value?.x)
        assertEquals(null, client.maybeWrap(Point, Point(1, 2), empty = true))
        val twig = Twig(1, listOf(Twig(2, listOf(Twig(3, emptyList())))))

        assertEquals(3, client.countTwigs(Int.adapter, twig))

        val described by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var supplied by 0
            val repeated by Repeat(String.adapter, Literal("x"), count)
            val wrapped by MaybeWrap(Int.adapter, count, Literal(false))
            val absent by MaybeWrap(Int.adapter, count, Literal(true))

            Consume(Int.adapter) {
                supplied += Literal(1)
                supplied
            }

            val found = Occurrences(String.adapter, repeated, Literal("x")) * Literal(1000)
            val box = wrapped.Let { it.Value }.OrElse(Literal(-1)) * Literal(100)

            found + box + absent.Let { it.Value }.OrElse(Literal(-1)) * Literal(10) + supplied
        }

        assertEquals(2000 + 200 - 10 + 1, described(2))
    }

    // A field typed by a nullable type parameter holds a builtin as one leaf, like a nullable
    // builtin anywhere: a list of them crosses both ways, and the program passes such a value on.
    @Test
    fun nullableTypeParameterLayout() = generic { client ->
        assertEquals(1, client.countBag(Bag(listOf("a", null))))
        assertEquals(listOf("a", null), client.bagged().items)

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val bagged by Bagged()
            val local by Bag.Reference(String.adapter, ListOf(Literal("b"), Null))
            val linked by Linked(count, count + Literal(1))
            val relinked by Linked(Literal(5), linked.Next)
            val nexts by ListOf(linked.Next, Optional(Literal(7)))

            CountBag(local).ToString() + bagged.Items.Contains(Literal("a")).ToString() + "," +
                relinked.Next.OrElse(Literal(0)).ToString() + "," + nexts.JoinToString() + "," +
                nexts.Contains(Optional(Literal(3))).ToString()
        }

        assertEquals("1true,3,3, 7,true", described(2))
    }

    // A nullable type parameter takes the layout Kotlin gives its argument: a sealed value is one
    // leaf, and a nullable argument stays nullable once, inside a list as in a field.
    @Test
    fun nullableTypeArguments() = generic { client ->
        val tokens = client.tokens().items

        assertEquals(2, client.countTokens(Bag(listOf(Token.Word("a"), null, Token.Stop))))
        assertEquals("a", (tokens[0] as Token.Word).text)
        assertEquals(listOf(null, Token.Stop), tokens.drop(1))
        assertEquals(1, client.countNullables(Bag(listOf("a", null))))
        assertEquals(listOf("a", null), client.nullables().items)
        assertEquals(null, client.linkToken(Token.Stop, null).next)
        assertEquals(Token.Stop, client.nextToken(Link(Token.Word("w"), Token.Stop)))

        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val returned by Tokens()
            val words = ListOf(Optional(Token.Word(Literal("b"))), Null)
            val tokens by CountTokens(Bag.Reference(Token, words))
            val texts = ListOf(Optional(Literal("c")), Null, Null)
            val nullables by CountNullables(Bag.Reference(String.adapter.nullable, texts))
            val linked by LinkToken(Token.Word(Literal("w")), Token.Word(Literal("n")))

            returned.Items.Size.ToString() + returned.Items[1].IsNull().ToString() + "," +
                tokens.ToString() + nullables.ToString() + "," + NextToken(linked).ToString()
        }

        assertEquals("3true,11,Word(text=n)", described(0))
    }

    // A generic function takes a sealed or a nullable type argument, whose values cross like
    // Kotlin types them, a null one as null.
    @Test
    fun nullableGenericValues() = generic { client ->
        assertEquals(Token.Stop, client.firstPresent(Token, listOf(null, Token.Stop)))
        assertEquals(null, client.echo(Int.adapter.nullable, null))
        assertEquals(3, client.firstPresent(Int.adapter.nullable, listOf(null, 3)))
        assertEquals(listOf(null, null), client.repeat(String.adapter.nullable, null, 2))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val word by FirstPresent(Token, ListOf(Null, Optional(Token.Word(Literal("b")))))
            val present by FirstPresent(Int.adapter.nullable, ListOf(Null, Optional(count)))
            val echoed by Echo(Int.adapter.nullable, Null(Int))

            word.ToString() + "," + present.OrElse(Literal(-1)).ToString() + "," +
                echoed.ToString()
        }

        assertEquals("Word(text=b),2,null", described(2))
    }

    // A generic flow function streams values of a type parameter, which cross like those of any
    // flow: collected directly, and read or returned by programs.
    @Test
    fun genericFlows() = generic { client ->
        assertEquals(listOf("x", "x", "x"), client.stream(String.adapter, "x", 3).toList())
        assertEquals(listOf(1, 1), client.stream(Point, Point(1, 2), 2).toList().map { it.x })

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val counted by Stream(String.adapter, Literal("y"), count).Count()
            val first by Stream(Point, Point(count, Literal(5)), count).First()

            counted.ToString() + "," + first.Y.ToString()
        }

        assertEquals("2,5", described(2))

        val streamed by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Stream(Int.adapter, count, count)
        }

        assertEquals(listOf(3, 3, 3), streamed(3).toList())
    }

    // A function takes a generic input model, built directly or by a program.
    @Test
    fun genericInputs() = generic { client ->
        assertEquals("a,2,null", client.describeFilter(Filter("a", 2, null)))
        assertEquals("a,5,b", client.describeFilter(Filter("a", 5, "b")))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val absent = Filter.Reference(String.adapter, Literal("x"), count, Null(String))
            val first = DescribeFilter(absent)
            val given = Optional(Literal("z"))
            val present = Filter.Reference(String.adapter, Literal("y"), count, given)
            val second = DescribeFilter(present)

            first + "/" + second
        }

        assertEquals("x,3,null/y,3,z", described(3))
    }

    // A generic model holds a list of itself.
    @Test
    fun recursiveModel() = generic { client ->
        fun size(tree: Tree<Int>): Int = 1 + tree.children.sumOf { size(it) }

        assertEquals(8, size(client.tree(3)))

        val counted by client.programs.creating(Int.adapter, Int.adapter) { depth ->
            val tree by Tree(depth)
            Return(tree.Children.Size + tree.Children.First().Children.Size)
        }

        assertEquals(3 + 0, counted(3))
    }

    // A generic model holds itself with arguments of its own, which make one more model.
    @Test
    fun fixedTypeArguments() = generic { client ->
        val fixed = client.fixed("a")

        assertEquals("a", fixed.value)
        assertEquals(1, fixed.ints.single().value)
        assertEquals(emptyList(), fixed.ints.single().ints)
    }

    // Models holding a list of themselves cross to the server too, generic ones included.
    @Test
    fun recursiveInputs() = generic { client ->
        val node = Node(1, listOf(Node(2, emptyList()), Node(3, listOf(Node(4, emptyList())))))

        assertEquals(1 + 2 + 3 + 4, client.weigh(node))
        assertEquals(3, client.count(Twig(1, listOf(Twig(2, listOf(Twig(3, emptyList())))))))

        val counted by client.programs.creating(Forest, Int.adapter) { forest ->
            val first = forest.Shoots.First()
            Return(first.Value + first.Shoots.Size + first.Shoots.First().Shoots.Size)
        }

        val shoot = Shoot(5, listOf(Shoot(6, listOf(Shoot(7, emptyList()))), Shoot(8, emptyList())))
        assertEquals(5 + 2 + 1, counted(Forest(listOf(shoot))))
    }

    // A generic function has a receiver, like a Kotlin extension, an object included.
    @Test
    fun receivers() = generic { client ->
        assertEquals(listOf("a", "a"), client.twice(String.adapter, "a"))
        assertEquals(2, client.secondOrNull(Int.adapter, listOf(1, 2)))
        assertEquals(null, client.secondOrNull(Int.adapter, listOf(1)))
        assertEquals(listOf("b", "b", "b"), client.filled(String.adapter, 3, "b"))
        assertEquals(4, context(client) { Shelf.store(Int.adapter, 4) }.value)

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val twice by Literal("x").Twice(String.adapter)
            val second by twice.SecondOrNull(String.adapter)
            val filled by count.Filled(String.adapter, Literal("y"))
            val stored by Shelf.Store(Int.adapter, count)

            val text = twice.JoinToString() + second.OrElse(Literal("-")) + filled.JoinToString()
            text + stored.Value.ToString()
        }

        assertEquals("x, x" + "x" + "y, y" + "2", described(2))
    }

    // A generic function takes defaults, which the server computes when a program leaves them
    // out, from the values of the type parameter too.
    @Test
    fun defaults() = generic { client ->
        assertEquals(listOf("a", "a"), client.pad(String.adapter, "a"))
        assertEquals(listOf("a"), client.pad(String.adapter, "a", 1))
        assertEquals(listOf(1, 1), client.duo(Int.adapter, 1))
        assertEquals(listOf(1, 2), client.duo(Int.adapter, 1, 2))
        assertEquals(listOf("a", null), client.withOther(String.adapter, "a"))
        assertEquals(listOf("a", "b"), client.withOther(String.adapter, "a", "b"))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val padded by Pad(String.adapter, Literal("p"))
            val counted by Pad(String.adapter, Literal("q"), count)
            val duo by Duo(Point, Point(count, Literal(5)))
            val other by WithOther(String.adapter, Literal("w"))
            val given by WithOther(String.adapter, Literal("w"), Optional(Literal("o")))

            val text = padded.JoinToString() + "/" + counted.JoinToString() + "/"
            text + duo.Last().Y.ToString() + "/" + other.JoinToString() + "/" + given.JoinToString()
        }

        assertEquals("p, p/q, q, q/5/w, null/w, o", described(3))
    }

    // A generic model has defaults, which a program leaves out like a direct call.
    @Test
    fun genericDefaults() = generic { client ->
        assertEquals(listOf("a", "a", null), client.serve(String.adapter, Request("a")))
        assertEquals(listOf("a", "b"), client.serve(String.adapter, Request("a", 1, "b")))
        assertEquals(3, client.resize(String.adapter, Sized("s"), 2).size)

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val left = Request.Reference(String.adapter, Literal("r"), Null, Null)
            val first by Serve(String.adapter, left)
            val other = Optional(Optional(Literal("t")))
            val given = Request.Reference(String.adapter, Literal("s"), count, other)
            val second by Serve(String.adapter, given)

            val resized by Resize(Int.adapter, Sized.Reference(Int.adapter, count, count), count)

            first.JoinToString() + "/" + second.JoinToString() + "/" + resized.Size.ToString()
        }

        assertEquals("r, r, null/s, s, s, t/6", described(3))
    }

    // A callback of the client takes and gives values of a type parameter, nullable too, from a
    // direct call or from the input of a program.
    @Test
    fun callbacks() = generic { client ->
        assertEquals("a", client.confirmValue(String.adapter, "a") { it == "a" })
        assertEquals(null, client.confirmValue(String.adapter, "b") { it == "a" })
        assertEquals(2, client.confirmValue(Point, Point(1, 2)) { it.x == 1 }?.y)

        assertEquals(2, client.prefer(Int.adapter, 1, 2) { first, second ->
            second ?: first
        })

        assertEquals(1, client.prefer(Int.adapter, 1, null) { first, second ->
            second ?: first
        })

        assertEquals(null, client.prefer(Int.adapter, 1, 2) { _, _ ->
            null
        })

        val preferred = client.prefer(Point, Point(1, 2), null) { first, second ->
            second ?: Point(first.y, first.x)
        }

        assertEquals(2, preferred?.x)

        val confirmed by client.programs.creating(Check, Int.adapter) { check ->
            ConfirmValue(Int.adapter, check.Value, check.Check).OrElse(Literal(-1))
        }

        assertEquals(3, confirmed(Check(3) { it > 2 }))
        assertEquals(-1, confirmed(Check(1) { it > 2 }))
    }

    // A receiver takes a generic flow with a default and a lambda, and a callback may be left out.
    @Test
    fun receiverFlows() = generic { client ->
        assertEquals(listOf("a", "a"), client.repeated(String.adapter, "a").toList())
        assertEquals(listOf(1, 1, 1), client.repeated(Int.adapter, 1, 3).toList())

        val visited = mutableListOf<Int>()

        assertEquals(2, client.visit(Int.adapter, listOf(1, 2)) { visited += it })
        assertEquals(listOf(1, 2), visited)
        assertEquals(1, client.visit(Int.adapter, listOf(3)))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val repeated by Literal("r").Repeated(String.adapter).Count()
            val counted by Literal("s").Repeated(String.adapter, count).Count()
            val iterated by count.Iterate(Int.adapter, Literal(3)) { it * Literal(2) }
            val sized by Visit(Int.adapter, ListOf(count, count))

            val text = repeated.ToString() + counted.ToString() + "/" + iterated.ToString()
            text + "/" + sized.ToString()
        }

        assertEquals("23/24/2", described(3))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun generic(block: suspend (RemexClient<GenericClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(GenericServerEnvironment(), transport)
            val client = RemexClient(GenericClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
